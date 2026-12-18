# People Registry

Spring Boot 3.5 / Java 21 REST API storing people of different types (students, employees, retirees, ...).
The core does not know the concrete types: a new person type is added by adding classes only, and create,
edit, search and CSV import pick it up automatically.

## Run

```bash
docker compose up -d && mvn spring-boot:run -Dspring-boot.run.profiles=postgres   # PostgreSQL 17
mvn spring-boot:run                                    # quick start without Docker: H2 file database in ./data
mvn verify                                             # needs Docker: tests run on PostgreSQL via Testcontainers
```

* Swagger UI: http://localhost:8080/swagger-ui.html (request bodies documented per person type)
* Health and metrics: `/actuator/health`, `/actuator/metrics`

## API

| Endpoint | Purpose |
|---|---|
| `GET /api/people?<criteria>&page=&size=&sort=` | the single search endpoint (paginated) |
| `POST /api/people` | the single create endpoint, any type |
| `PUT /api/people/{id}` | the single edit endpoint, any type, optimistic locking |
| `GET/POST /api/employees/{id}/positions`, `DELETE .../{positionId}` | positions of an employee |
| `POST /api/imports` (multipart `file`) | asynchronous CSV import, returns `202` + job |
| `GET /api/imports/{id}` | import status, creation/start/finish date, processed rows, progress |

Errors are returned as RFC 7807 problem details (`400` validation, `404`, `409` conflicts).

### Create / edit

```json
POST /api/people
{ "type": "STUDENT", "firstName": "Anna", "lastName": "Kowalska", "pesel": "02251012344",
  "height": 165, "weight": 58.5, "email": "anna@example.com",
  "universityName": "Warsaw University of Technology", "yearOfStudy": 2,
  "fieldOfStudy": "Computer Science", "scholarship": 1200.00 }
```

`PUT /api/people/{id}` takes the same body plus `"version"` (from the last read). If the person was
changed in the meantime the request fails with `409` instead of overwriting the other change
(explicit version check + JPA `@Version` for a commit racing between read and write).
Birth date and gender are derived from the PESEL; PESEL is unique (checked + DB unique constraint).

### Search

Criteria are generated from the JPA metamodel of `Person` and of every registered type:

* text attribute `x` → `?x=kow` (contains, ignore case)
* number / date attribute `x` → `?xFrom=..&xTo=..` (inclusive)
* enum attribute → `?gender=FEMALE`
* special: `type=STUDENT,EMPLOYEE`, `ageFrom/ageTo` (translated to a birth date range)

Example: `GET /api/people?type=EMPLOYEE&lastName=now&currentSalaryFrom=5000&professionCountFrom=2&ageTo=40&page=0&size=20&sort=lastName,asc`.
An unknown criterion returns `400` with the list of available criteria. Type specific attributes are matched
with a subquery on that type, so `currentSalaryFrom` returns only employees.

You can sort by any field, also one that only some types have: `sort=currentSalary,desc` puts employees
first, highest salary on top, and everybody else after them (they have no salary, so they always go last,
whichever direction you pick). Several `sort` parameters can be combined. Spring Data on its own can only
sort by fields of `Person`, so the sort is built from the same metamodel as the criteria, and a new type's
fields are sortable right away. Ask for a field that does not exist and you get `400` with the list of the
ones that do.

### Positions

`{ "name": "Senior Developer", "salary": 12000, "startDate": "2019-01-01", "endDate": null }`
(`endDate: null` = still held). Periods are inclusive and may not overlap; the employee row is locked
(`PESSIMISTIC_WRITE`) for the check + insert, so concurrent requests cannot both pass the overlap check.
Every position increments the employee's `professionCount` (returned in `EmployeeDto`, searchable as
`professionCountFrom/To`); a position active today becomes the employee's current position and salary.

### CSV import

```
TYPE,firstName,lastName,pesel,height,weight,email,<type specific columns>
STUDENT,...,universityName,yearOfStudy,fieldOfStudy,scholarship
EMPLOYEE,...,employmentStartDate,currentPosition,currentSalary
RETIREE,...,pension,yearsWorked
```

See `samples/people.csv`. A header row (first column `TYPE`/`TYP`) is optional.

* All or nothing: the whole file is imported in one transaction; any invalid row, unknown type or
  duplicate PESEL rolls everything back and the job ends `FAILED` with the row number in `errorMessage`.
* Any size: the upload is streamed to disk, the file is read record by record, and every `batch-size`
  rows the persistence context is flushed (JDBC batch inserts) and cleared, so memory use is constant.
  Verified: 300 000 rows (29 MB) with `-Xmx256m` in about 45 s on H2.
* Asynchronous: `POST` returns `202` immediately; the job runs on a dedicated single-thread executor.
* Progress: `ImportProgressTracker` measures bytes read and writes `processedRows`/`progressPercent`
  every `progress-step-percent` percent, in a separate `REQUIRES_NEW` transaction (visible while the
  import transaction is still open). The final `COMPLETED` status is the last statement *of the import
  transaction*, so rows and status are committed atomically.
* One at a time: a second import while one is running gets `409`. Jobs left `RUNNING` by a restart are
  marked `FAILED` on startup. (`ImportLock` is in-process; a multi-node deployment would use a DB lock.)

## Tests

`mvn verify` runs 92 tests and measures coverage with JaCoCo. Right now it is about 95% of lines and 82% of
branches, and the build fails if lines drop below 90%. The report lands in `target/site/jacoco/index.html`.

The integration tests run on a real PostgreSQL 17 started by Testcontainers. I did not want H2 here, because
locking, transactions and batch inserts are exactly the things that behave differently between the two.

What is covered:

* Creating, editing, searching and sorting every type, with the unhappy paths too: validation errors, a stale
  `version`, a PESEL that belongs to someone else, wrong values in search criteria, age ranges checked to the
  day, and `_` or `%` in a search being treated as plain characters.
* Error responses: broken JSON, text where a number is expected, `/api/people/abc`, an unknown sort field,
  an upload with no file or an empty one.
* Races. A few threads edit the same version of a person, create the same PESEL or add overlapping
  positions at the same moment, and the test checks that exactly one of them gets through.
* CSV import: the happy path, rollback on a bad row or a duplicate PESEL, a second import while one is
  running, a file with only a header, the `COMPLETED` status committed together with the rows, and jobs left
  hanging by a restart.
* Adding a new type. This was the main requirement, so it gets the most attention. `VOLUNTEER` exists only in
  the test sources (one package plus one migration) and no production class knows about it. It still goes
  through everything the built-in types do: create, edit with optimistic locking, refusing to edit a
  volunteer as a student and the other way round, search and sorting by its own fields, CSV import mixed
  with other types and rollback on its bad rows, and the Swagger docs. A second test type, `MENTOR`, also has
  an `organization` field, so I can check that searching and sorting by a field two types share covers both.
* An architecture test that breaks the build if a class outside the `types` package refers to a concrete
  type, or if one type depends on another. I checked that it really fails by planting such an import.

The unit tests cover PESEL parsing, turning search values into every supported Java type, the progress
tracker and the byte counter. The 100M-row import below was a manual run; it takes hours, so it stays out of
the build.

## Performance

I wanted to see whether the import really keeps memory and speed flat on a big file, so I ran it on my
laptop (Windows, PostgreSQL 17 in Docker, app with `-Xmx256m`, `batch-size` 1000):

| File | Result |
|---|---|
| 300 000 rows, 29 MB (H2) | imported in about 45 s |
| 1 000 000 rows (H2) | imported in about 150 s; 0 rows visible to other connections until commit |
| 1 000 000 rows with an invalid last row (H2) | `FAILED` with the row number, everything rolled back |
| 100 000 000 rows, 10.3 GB (PostgreSQL) | upload 530 s; insert rate steady at about 10 000 rows/s from 7M to 39M rows (65 min); old generation 34 MB to 37 MB, 0 full GCs; 0 rows visible during the whole run |

I did not finish the full 100M run. The first attempt stopped at about 38M rows because the laptop went to
sleep and Docker stopped the database (a nice accidental test: everything was rolled back and the job was
marked `FAILED` on restart). I stopped the second one myself at about 9M rows (rolled back, 0 rows left).
A full run would take about 3 hours and about 37 GB of database storage.

Heap in VisualVM: the upload until 13:30, then the import. The used heap stays in the same band, with no
upward trend:

![Heap during the import](docs/heap-during-import.jpg)

## Design decisions and trade-offs

Things I would expect to be asked about, and what I would change for production:

* One transaction for the whole file. The requirement is all or nothing, and memory
  stays constant because rows are flushed and the persistence context cleared every batch; the
  uncommitted rows live in the database, not in the JVM. The cost is a very long transaction: the database
  must hold all of it, the WAL grows with the file, and a rollback leaves dead rows to vacuum. For files of
  this size a production system would rather load into a staging table (ideally with PostgreSQL `COPY`) and
  move the rows into `persons` in one short statement, or swap a partition.
* No query per row. PESEL uniqueness is checked by the unique constraint, IDs come from a sequence with
  `allocationSize` 50, and `reWriteBatchedInserts` turns each JDBC batch into a multi-row `INSERT`, so every
  batch costs the same no matter how many rows were already imported.
* `JOINED` inheritance. Each type has its own table with `NOT NULL` columns, instead of one wide table
  full of nullable columns (`SINGLE_TABLE`). The price is a join per read, and type specific search criteria
  are subqueries on the subtype table.
* Overlapping positions. Prevented by locking the employee row (`PESSIMISTIC_WRITE`) for the check and
  the insert, which works on every database. On PostgreSQL alone an exclusion constraint
  (`EXCLUDE USING gist` on a `daterange`) would enforce it in the schema itself.
* One import at a time. `ImportLock` is an in-process flag; with several application instances it would
  become a database lock (for example a PostgreSQL advisory lock).
* Search from the metamodel. Every attribute is searchable without code; a public API might need a
  whitelist of searchable attributes and indexes for the popular ones.

## Adding a new person type

You only add files, nothing that already exists has to change:

1. An entity that `extends Person`, with `@DiscriminatorValue("NEW_TYPE")`. That value is the type name used
   in JSON, in the CSV file and in the database.
2. `CreateXCommand extends CreatePersonCommand` and `UpdateXCommand extends UpdatePersonCommand`, with the
   validation annotations.
3. `XDto extends PersonDto`.
4. `XMapper implements PersonTypeMapper<...>`; the common fields are handled by `PersonBaseMapper`.
5. `@Component XStrategy extends AbstractPersonTypeStrategy<...>`, which also lists the type's CSV columns.
6. A Flyway migration that creates the type's table.

On startup `PersonTypeRegistry` picks up the new strategy and from then on the type works everywhere: Jackson
accepts the new `type` value on create and edit, the search and sort get its fields, the CSV import accepts
its rows and Swagger documents its request body. Editing never looks at a specific type: the service loads a
`Person`, the registry finds the strategy by the command that came in, checks that the person in the database
is of the same type and lets the strategy apply the changes.

I tried it on a made-up `WORKER` type (five classes and one migration, without touching anything else) and
create, edit, search, sort, import and the docs all worked; the whole test suite passed with it in place.
The test-only `VOLUNTEER` and `MENTOR` types keep proving this on every build.

## Structure

```
person/       core: Person, commands, DTO, mappers, strategy + registry, search, service, controller
types/        one package per person type (student, employee + positions, retiree)
imports/      CSV import: controller, service, async runner, transactional importer, progress tracker
common/       errors (ProblemDetail), PESEL validation, paging
```
