# Construction Project Management REST API

An enterprise-style construction project management backend built with **Java, Jersey/JAX-RS, Oracle Database, JDBC, PL/SQL and Maven**.

The implemented REST API provides project financial summaries and employee endpoints, backed by an Oracle database. The database layer includes project, employee, vendor, budget line and invoice management, financial constraints, a PL/SQL finance package and an invoice approval trigger.

The repository also contains design specifications for a future Oracle ADF Business Components and ADF BC REST implementation. **The ADF components and services are not implemented.**

No frontend.

## Project status

| Component | Implementation and verification status |
|---|---|
| Oracle schema, constraints, indexes, sample data and queries | Implemented and executed against Oracle Database. **42 database checks passed.** |
| `PROJECT_FINANCE_PKG` and invoice approval trigger | Implemented, compiled and exercised through Oracle database tests. |
| Business rules library (`business-rules`) | Implemented and unit-tested with JUnit 5. |
| Jersey service, JDBC repositories, response and exception layers | Implemented and tested. |
| Jersey JAX-RS resources and standalone API | Implemented, compiled and run against Oracle Database. Financial summary and employee endpoints verified. |
| Maven build | **46 tests passed** across the project modules. |
| Postman/Newman verification | Verified Jersey-only collection: **3 requests, 6 assertions, 0 failures.** |
| Oracle ADF Business Components (EO/VO/AM/associations/view links) | Not implemented as ADF XML. Design/build specification provided in `adf-business-components/README.md`. |
| ADF BC REST services | Not implemented or run. Design specification provided in `adf-rest-services/README.md`. |
| Full Postman collection | Contains 59 requests. The complete collection, including ADF-dependent requests, has not been fully verified. |

## Architecture

### Implemented architecture

```text
              Postman / REST clients
                       |
                       |
                Jersey / JAX-RS
                       |
          +------------+-------------+
          |                          |
   Financial Summary           Project Employees
       Endpoint                    Endpoint
          |                          |
          +------------+-------------+
                       |
                 Service Layer
                       |
                Repository Layer
                       |
                      JDBC
                       |
              Oracle Database
                       |
        +--------------+--------------+
        |              |              |
      Tables        Constraints    Indexes
        |              |              |
        +--------------+--------------+
                       |
               PL/SQL Finance Package
                       |
                Approval Trigger
```

### Planned ADF architecture

The repository also documents a potential ADF implementation:

```text
ADF Business Components
          |
   Entity Objects (EO)
          |
   View Objects (VO)
          |
 Application Modules (AM)
          |
      ADF BC REST
          |
       WebLogic
```

This is a design specification only. It has not been implemented or deployed.

### Design principles

- Keep financial calculations in the database finance package.
- Keep field, status and date validation rules in the Java business-rules module.
- Use database constraints as the final safeguard for data integrity.
- Separate REST resources, business services and JDBC repositories.
- Return consistent API errors without exposing SQL statements or stack traces.

## Repository layout

```text
construction-pm-api/
│
├── database/
│   ├── 01-04 SQL scripts
│   ├── 05_queries.sql
│   └── run_all.sql
│
├── business-rules/
│   └── Java business rules and JUnit tests
│
├── adf-business-components/
│   └── README.md
│
├── adf-rest-services/
│   └── README.md
│
├── jersey-api/
│   └── Jersey REST API, JDBC repositories and services
│
├── tests/
│   ├── database/
│   └── test documentation
│
├── postman/
│   ├── construction-pm-api.postman_collection.json
│   ├── jersey-verified-tests.postman_collection.json
│   └── Postman environments
│
├── .github/
│   └── workflows/
│       └── ci.yml
│
└── README.md
```

## Database schema

The database models the following relationships:

- `PROJECTS 1-N EMPLOYEES`
- `PROJECTS 1-N BUDGET_LINES`
- `PROJECTS 1-N INVOICES`
- `VENDORS 1-N INVOICES`
- `BUDGET_LINES 1-N INVOICES`

### Data integrity

- Monetary values use `NUMBER(15,2)`.
- Primary keys use sequences and `BEFORE INSERT` triggers.
- Unique constraints protect project codes, employee numbers, vendor codes, project budget cost codes and vendor invoice numbers.
- CHECK constraints validate statuses, dates, positive monetary amounts and email formats.
- A composite foreign key ensures an invoice cannot reference a budget line belonging to a different project.
- Project deletion is restricted when dependent budget lines or invoices exist.

### Financial controls

The `TRG_INVOICES_BUDGET_CHECK` compound trigger prevents an invoice from being approved or paid when the approved and paid expenditure would exceed its budget allocation.

The trigger avoids the mutating-table problem associated with `ORA-04091`.

**Approved expenditure** includes invoices with status `APPROVED` or `PAID`.

Invoice status flow:

```text
DRAFT
  |
SUBMITTED
  |
  +------> APPROVED ------> PAID
  |
  +------> REJECTED ------> DRAFT
```

## REST API endpoints

The implemented Jersey API exposes the following endpoints.

### 1. Project financial summary

```http
GET /api/v1/projects/{projectId}/financial-summary
```

Example:

```http
GET http://localhost:8081/api/v1/projects/101/financial-summary
```

Example response:

```json
{
  "projectId": 101,
  "projectCode": "TOR-2026-001",
  "projectName": "Commercial Building Project",
  "totalBudget": 500000.00,
  "approvedInvoiceTotal": 185000.00,
  "remainingBudget": 315000.00,
  "invoiceCount": 6
}
```

`invoiceCount` includes all invoices belonging to the project, regardless of status.

### 2. Project employees

```http
GET /api/v1/projects/{projectId}/employees
```

Optional status filter:

```http
GET /api/v1/projects/{projectId}/employees?status=ACTIVE
```

Supported statuses:

- `ACTIVE`
- `ON_LEAVE`
- `TERMINATED`

Example response:

```json
[
  {
    "employeeId": 2,
    "employeeNumber": "EMP-0002",
    "firstName": "Daniel",
    "lastName": "Okafor",
    "jobTitle": "Site Engineer",
    "employmentStatus": "ACTIVE"
  }
]
```

### Error handling

The API uses a consistent error response format:

```json
{
  "status": 404,
  "error": "Not Found",
  "message": "Project 999999 was not found.",
  "details": [],
  "timestamp": "..."
}
```

Supported scenarios:

| HTTP status | Meaning |
|---|---|
| 200 | Successful request |
| 400 | Invalid project ID or filter |
| 404 | Project not found |
| 409 | Conflict |
| 500 | Internal server error |

Authentication and authorization are not implemented in this project. `401` and `403` handling is therefore not configured.

## How to run locally

### Prerequisites

- JDK 17 (JDK 8–21 compatible project bytecode)
- Maven 3.8+
- Docker
- Postman or Newman (optional)

### 1. Start Oracle Database

Set local database passwords in your terminal. Use your own values:

```bash
export ORACLE_PASSWORD="your-local-oracle-password"
export APP_USER_PASSWORD="your-local-app-password"
```

Start Oracle Database Free:

```bash
docker run -d --name oracle -p 1521:1521 \
  -e ORACLE_PASSWORD="$ORACLE_PASSWORD" \
  -e APP_USER=constr \
  -e APP_USER_PASSWORD="$APP_USER_PASSWORD" \
  -v "$PWD:/work" \
  gvenzl/oracle-free:23-slim-faststart
```

Wait for the database to become ready:

```bash
docker logs -f oracle
```

Once the database is ready, install the schema:

```bash
docker exec -w /work/database oracle \
  sqlplus constr/"$APP_USER_PASSWORD"@//localhost/FREEPDB1 @run_all.sql
```

### 2. Run database tests

```bash
docker exec oracle \
  sqlplus -s constr/"$APP_USER_PASSWORD"@//localhost/FREEPDB1 \
  @/work/tests/database/db_tests.sql
```

Expected result:

```text
Passed: 42
Failed: 0
```

### 3. Build and run unit tests

From the project root:

```bash
mvn -B -ntp verify
```

This builds the modules, runs the automated tests and packages the Jersey WAR.

The verified build completed with **46 passing tests**.

### 4. Run the Jersey API locally

Set the database connection variables in the same terminal used to start the API:

```bash
export DB_URL="jdbc:oracle:thin:@//localhost:1521/FREEPDB1"
export DB_USER="constr"
export DB_PASSWORD="$APP_USER_PASSWORD"
```

Start the standalone Jersey application:

```bash
mvn -f jersey-api/pom.xml exec:java \
  -Dapi.baseUri=http://localhost:8081/api/v1/
```

The API runs at:

```text
http://localhost:8081/api/v1/
```

Test the financial summary:

```bash
curl http://localhost:8081/api/v1/projects/101/financial-summary
```

Test active employees:

```bash
curl "http://localhost:8081/api/v1/projects/101/employees?status=ACTIVE"
```

Test invalid project ID:

```bash
curl -i http://localhost:8081/api/v1/projects/abc/financial-summary
```

Expected: `400 Bad Request`.

Test a nonexistent project:

```bash
curl -i http://localhost:8081/api/v1/projects/999999/financial-summary
```

Expected: `404 Not Found`.

### 5. Postman and Newman tests

Import the verified Jersey-only collection:

```text
postman/jersey-verified-tests.postman_collection.json
```

Run it using:

```bash
npx newman run postman/jersey-verified-tests.postman_collection.json
```

Verified results:

```text
Requests executed: 3
Test scripts executed: 3
Assertions: 6
Failures: 0
```

The full Postman collection also contains ADF-dependent requests. Those require an implemented and running ADF service and have not been fully verified.

## Technology stack

| Technology | Purpose |
|---|---|
| Java | Backend application and business rules |
| Jersey 2.35 | REST API implementation |
| JAX-RS 2.1 | REST resource definitions |
| JDBC | Oracle database connectivity |
| Oracle Database 23ai Free | Relational database |
| SQL and PL/SQL | Schema, constraints, financial logic and triggers |
| Maven | Build and dependency management |
| JUnit 5 | Automated unit testing |
| Postman / Newman | REST API testing |
| Docker | Local Oracle database environment |
| GitHub Actions | CI workflow |

The project uses Java 8-compatible bytecode and the `javax.*` namespace for its Jersey 2.35 implementation.

## Continuous integration

The GitHub Actions workflow is located at:

```text
.github/workflows/ci.yml
```

It contains two jobs:

1. **Java unit tests:** Sets up Java 17, runs Maven verification and packages the application.
2. **Oracle database tests:** Starts Oracle Database Free, installs the schema and runs the database test suite.

## Known limitations and future improvements

- ADF Business Components are specified but not implemented as ADF XML.
- ADF BC REST services are designed but not deployed or tested.
- Lowering a budget allocation below existing approved expenditure is not blocked by the current invoice trigger.
- The unpooled `DriverManager` fallback in `JndiOrEnvConnectionProvider` is intended for local development.
- Authentication and authorization are not implemented.
- The complete Postman collection has not been verified against a deployed ADF environment.

## Verification summary

| Verification | Result |
|---|---:|
| Oracle database checks | 42 passed |
| Maven automated tests | 46 passed |
| Newman requests | 3 passed |
| Newman assertions | 6 passed |
| Financial summary endpoint | HTTP 200 verified |
| Employee endpoint | HTTP 200 verified |
| Invalid project ID | HTTP 400 verified |
| Nonexistent project | HTTP 404 verified |

---

**Project:** Construction Project Management REST API
**Primary focus:** Java backend development, REST API design, Oracle database integration, SQL/PLSQL and automated testing.