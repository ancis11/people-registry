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

Sorting (`sort=field,asc|desc`, repeatable) works on common and type specific fields, e.g.
`sort=currentSalary,desc`. People of other types have no value there and go last in both directions. The list
of sortable fields also comes from the metamodel; an unknown field returns `400` with that list.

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

`mvn verify` runs 92 tests and checks the coverage with JaCoCo (about 94% of lines, 80% of branches; the build
fails below 90% of lines). The report ends up in `target/site/jacoco/index.html`.

Integration tests run against a real PostgreSQL 17 in a Testcontainers container, not H2, because locking,
transactions and batch inserts behave differently there. What they cover:

* create, edit and search for every person type, including validation errors, stale versions, PESEL taken by
  someone else, every kind of search criterion, inclusive age ranges and `_` / `%` treated literally
* error responses: malformed JSON, wrong field types, wrong path variables, sorting by an unknown field,
  upload without a file or with an empty one
* races: several threads editing the same version, creating the same PESEL or adding overlapping positions
  at the same moment; exactly one of them wins
* CSV import: success, rollback on an invalid row or a duplicate PESEL, one import at a time, a header-only
  file, the `COMPLETED` status committed together with the rows, jobs interrupted by a restart
* a new person type added by new classes only: `VOLUNTEER` exists only in the test sources (one package and
  one migration) and goes through the same cases as the built-in types: create with validation, unique PESEL
  across types, edit with optimistic locking, refusing to edit one type as another, search and sorting by its
  own fields, CSV import mixed with other types and rollback on its invalid rows, and the OpenAPI document.
  A second test-only type, `MENTOR`, shares the `organization` field with it, to check searching and sorting
  by a field that several types declare
* an architecture test that fails if a class outside the `types` package refers to a concrete type, or if one
  type depends on another

Unit tests cover PESEL parsing, the search value parsing for every supported Java type, the progress tracker
and the byte counter. The 100M-row import below was a manual test; it would take hours, so it is not part
of the build.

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

Only new files, nothing existing changes (the test-only `VOLUNTEER` type in
`src/test/java/.../types/volunteer` proves it in `NewPersonTypeIntegrationTest`):

1. Entity `extends Person` with `@DiscriminatorValue("NEW_TYPE")` (the public type name).
2. `CreateXCommand extends CreatePersonCommand`, `UpdateXCommand extends UpdatePersonCommand` with validation.
3. `XDto extends PersonDto`.
4. `XMapper implements PersonTypeMapper<...>` (uses `PersonBaseMapper` for common fields).
5. `@Component XStrategy extends AbstractPersonTypeStrategy<...>` listing its CSV columns.
6. Flyway migration `V<n>__x_table.sql` creating the subtype table.

The `PersonTypeRegistry` collects the strategy, Jackson learns the new `type` value, the search exposes the
new attributes and the CSV import accepts the new rows.

## Structure

```
person/       core: Person, commands, DTO, mappers, strategy + registry, search, service, controller
types/        one package per person type (student, employee + positions, retiree)
imports/      CSV import: controller, service, async runner, transactional importer, progress tracker
common/       errors (ProblemDetail), PESEL validation, paging
```
