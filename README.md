# People Registry

Spring Boot 3.5 / Java 21 REST API storing people of different types (students, employees, retirees, ...).
The core is type agnostic: **a new person type is added by adding classes only**, and create, edit,
search and CSV import support it automatically.

## Run

```bash
mvn spring-boot:run                                    # H2 file database in ./data
docker compose up -d && mvn spring-boot:run -Dspring-boot.run.profiles=postgres
mvn test                                               # 23 integration + unit tests
```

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

* **All or nothing:** the whole file is imported in one transaction; any invalid row, unknown type or
  duplicate PESEL rolls everything back and the job ends `FAILED` with the row number in `errorMessage`.
* **Any size:** the upload is streamed to disk, the file is read record by record, and every `batch-size`
  rows the persistence context is flushed (JDBC batch inserts) and cleared, so memory use is constant.
  Verified: 300 000 rows (29 MB) with `-Xmx256m` in about 45 s on H2.
* **Asynchronous:** `POST` returns `202` immediately; the job runs on a dedicated single-thread executor.
* **Progress:** `ImportProgressTracker` measures bytes read and writes `processedRows`/`progressPercent`
  every `progress-step-percent` percent, in a separate `REQUIRES_NEW` transaction (visible while the
  import transaction is still open). 100% is set only after commit.
* **One at a time:** a second import while one is running gets `409`. Jobs left `RUNNING` by a restart are
  marked `FAILED` on startup. (`ImportLock` is in-process; a multi-node deployment would use a DB lock.)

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
