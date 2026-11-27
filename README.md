# Construction Project Management REST API

A focused enterprise backend: construction **projects**, **employees**, **vendors**, **budget lines** and **invoices**,
exposed through **Oracle ADF Business Components REST** (standard CRUD) and **Jersey/JAX-RS** (custom financial and
staffing endpoints), on top of an **Oracle** schema with a **PL/SQL** finance package. No frontend.

## Honest status

| Part | State |
|---|---|
| Oracle schema, constraints, indexes, sample data, queries | Written. DDL/DML/queries syntax-parsed offline (sqlglot, Oracle dialect). **Not run on Oracle.** |
| `PROJECT_FINANCE_PKG` + approval trigger | Written. **Not compiled/run on Oracle.** `tests/database/db_tests.sql` is ready to verify it. |
| Business rules library (`business-rules`) | **Implemented and unit-tested** (JUnit 5, Java 8 bytecode). |
| Jersey service / repository (JDBC) / response / exception layers | Compiled (Java 8) and **unit-tested with fakes**. The JDBC code has **not** run against Oracle. |
| Jersey JAX-RS resources, mappers, app class, poms | Written. **Not compiled here** (Maven Central was unreachable, so Jersey/ojdbc jars were unavailable). CI compiles them on first push. |
| ADF Business Components (EO/VO/AM/associations/view links) | **Not implemented as ADF XML** - no JDeveloper/ADF available. Complete build spec in `adf-business-components/README.md`. |
| ADF BC REST services | **Not implemented/run.** Design in `adf-rest-services/README.md`. |
| Postman collection (59 requests) | Written, JSON-valid. **Not run.** ADF expectations are unverified. |

## Architecture

```
 Postman / clients
        |
   +----+--------------------------+
   |                               |
 ADF BC REST (WebLogic)        Jersey/JAX-RS (WAR or standalone)
 /rest/<ver>/Projects ...      /api/v1/projects/{id}/financial-summary
   |                           /api/v1/projects/{id}/employees
 ProjectsVO ... InvoicesVO       Resource -> Service -> Repository (JDBC)
   |                                                |
 ProjectEO ... InvoiceEO  --uses-->  business-rules  (plain Java, shared)
   |                                                |
   +---------------- Oracle Database ---------------+
        tables + constraints + PROJECT_FINANCE_PKG + trigger
```

Principles: **one place per rule.** Financial maths lives only in `PROJECT_FINANCE_PKG`; field/status/date rules live only in
`business-rules`; the database CHECK/UNIQUE/FK constraints and the approval trigger are the final safeguard.

### Repository layout
```
database/                 01-04 SQL (+05_queries.sql, run_all.sql)
adf-business-components/  business-rules/ (Java, tested) + README (JDeveloper build spec)
adf-rest-services/        ADF BC REST resource design
jersey-api/               Jersey module (WAR), Java 8 / javax.ws.rs / Jersey 2.35
tests/                    database tests + test overview
postman/                  collection + environments
.github/workflows/ci.yml  Maven tests + Oracle Free DB tests
```

## Database schema
`PROJECTS 1-N EMPLOYEES` (nullable FK, `ON DELETE SET NULL`), `PROJECTS 1-N BUDGET_LINES`,
`PROJECTS 1-N INVOICES`, `VENDORS 1-N INVOICES`, `BUDGET_LINES 1-N INVOICES`.
- Money: `NUMBER(15,2)`. Keys via sequences + BEFORE INSERT triggers (explicit IDs accepted; sequences start at 1000).
- Unique: project code, employee number, vendor code, `(project_id, cost_code)`, `(vendor_id, invoice_number)`.
- CHECKs: status lists, `end_date >= start_date`, `due_date >= invoice_date`, amounts `> 0`, email shape.
- **Composite FK** `invoices(budget_line_id, project_id) -> budget_lines(budget_line_id, project_id)` makes it impossible for an
  invoice to use a budget line from another project.
- Deleting a project is blocked while it has budget lines or invoices.
- `TRG_INVOICES_BUDGET_CHECK` (compound trigger, avoids ORA-04091): an invoice cannot be `APPROVED`/`PAID` if approved+paid
  spend on its budget line would exceed the allocation (`ORA-20010`).

"Approved expenditure" = invoices in status `APPROVED` or `PAID`. Invoice status flow (business layer):
`DRAFT -> SUBMITTED -> APPROVED | REJECTED`, `APPROVED -> PAID`, `REJECTED -> DRAFT`.

## Jersey endpoints
`GET /api/v1/projects/{projectId}/financial-summary`
```json
{ "projectId": 101, "projectCode": "TOR-2026-001", "projectName": "Commercial Building Project",
  "totalBudget": 500000.00, "approvedInvoiceTotal": 185000.00, "remainingBudget": 315000.00, "invoiceCount": 6 }
```
(`invoiceCount` counts all invoices of the project, any status. With the sample data it is 6.)

`GET /api/v1/projects/{projectId}/employees[?status=ACTIVE|ON_LEAVE|TERMINATED]`
```json
[ { "employeeId": 2, "employeeNumber": "EMP-0002", "firstName": "Daniel", "lastName": "Okafor",
    "jobTitle": "Site Engineer", "employmentStatus": "ACTIVE" } ]
```
Errors (same shape everywhere, never a stack trace or SQL):
```json
{ "status": 404, "error": "Not Found", "message": "Project 999999 was not found.", "details": [], "timestamp": "..." }
```
`400` bad id/filter, `404` unknown project, `409` conflict (type provided), `500` generic message (cause only in the log).
`401/403` are not implemented: no authentication is configured in this project.

## How to run

### 0. Prerequisites
JDK 8-21, Maven 3.8+, Docker (for a local Oracle), Postman or newman (optional).

### 1. Start Oracle and install the schema
```bash
docker run -d --name oracle -p 1521:1521 \
  -e ORACLE_PASSWORD=ChangeMe_sys1 -e APP_USER=constr -e APP_USER_PASSWORD=constr_pw \
  -v "$PWD:/work" gvenzl/oracle-free:23-slim-faststart
docker logs -f oracle            # wait for "DATABASE IS READY TO USE!"
docker exec -w /work/database oracle sqlplus constr/constr_pw@//localhost/FREEPDB1 @run_all.sql
```
**Verify the database layer:**
```bash
docker exec oracle sqlplus -s constr/constr_pw@//localhost/FREEPDB1 @/work/tests/database/db_tests.sql
```
Expect only `PASS` lines and `Failed: 0`. If a line says `FAIL`, fix before going further.
(Check `SHOW ERRORS` if the package or trigger reports compilation errors.)

### 2. Run the unit tests
```bash
mvn -B verify          # both modules; builds jersey-api/target/construction-jersey.war
```

### 3. Run the Jersey API locally (no WebLogic)
```bash
export DB_URL=jdbc:oracle:thin:@//localhost:1521/FREEPDB1 DB_USER=constr DB_PASSWORD=constr_pw
mvn -pl jersey-api -am compile exec:java
curl http://localhost:8080/api/v1/projects/101/financial-summary
curl "http://localhost:8080/api/v1/projects/101/employees?status=ACTIVE"
curl -i http://localhost:8080/api/v1/projects/abc/financial-summary      # 400
curl -i http://localhost:8080/api/v1/projects/999999/financial-summary   # 404
```
On WebLogic: deploy the WAR, create a JDBC data source with JNDI name `jdbc/ConstructionDS`
(see `jersey-api/src/main/webapp/WEB-INF/weblogic.xml`, unverified).

### 4. ADF part (needs JDeveloper 12.2.1.4)
Follow `adf-business-components/README.md` then `adf-rest-services/README.md`.

### 5. Postman / newman
Import `postman/*.json`, choose an environment, run the collection folders in order.
Jersey-only quick check against the standalone server:
```bash
npx newman run postman/construction-pm-api.postman_collection.json \
  -e postman/jersey-standalone.postman_environment.json \
  --folder "6. Project Financial Summary (Jersey)" --folder "7. Project Employees (Jersey)" \
  --folder "8. Invalid request scenarios" --folder "9. Not-found scenarios"
```
(Requests that depend on ADF-created data, and the ADF requests themselves, need the ADF service running.)

## Technology
Java 8 bytecode, Oracle ADF BC / ADF BC REST (12.2.1.4), Jersey 2.35 (JAX-RS 2.1, `javax.*` only), Jackson, Oracle JDBC
(ojdbc8), Oracle Database 19c+/23ai Free, PL/SQL, Maven, JUnit 5, Postman.

## Known limitations
- ADF components are specified, not built or run (see status table).
- Lowering `allocated_amount` below already-approved spend is not blocked by the trigger (only invoice changes are checked).
- The unpooled DriverManager fallback in `JndiOrEnvConnectionProvider` is for local development only.
- No authentication/authorisation (401/403 not applicable).
