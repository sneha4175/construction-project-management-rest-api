# Tests

| Layer | Location | Runs with | Status when authored |
|---|---|---|---|
| Rule unit tests (project, employee, vendor, budget, invoice, approval, transitions) | `adf-business-components/business-rules/src/test` | `mvn test` | **Executed: pass** (compiled `--release 8`, JUnit 5 console launcher) |
| Service / request-validation / exception-design unit tests | `jersey-api/src/test` | `mvn test` | **Executed: pass** (46 tests total across both modules) |
| Database: PK/UK/FK/CHECK/NOT NULL, ON DELETE behaviour, PL/SQL summary maths, NULL handling, invalid ids, approval trigger | `tests/database/db_tests.sql` | SQL*Plus/SQLcl, or CI job `oracle-database-tests` | **Written, not executed** (no Oracle available) |
| Integration: ADF BC REST CRUD + workflow + validation failures, Jersey endpoints | `postman/` | Postman or `newman` | **Written, not executed** (needs deployed services) |

Financial-calculation logic exists only in `PROJECT_FINANCE_PKG`, so it is tested by `db_tests.sql`, not duplicated in Java.
The JAX-RS resources/mappers (`jersey-api/.../resource`) have no unit tests yet; they are covered by the Postman collection.
