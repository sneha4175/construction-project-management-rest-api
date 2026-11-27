# ADF BC REST services

> **STATUS: NOT IMPLEMENTED / NOT EXECUTED** (no JDeveloper or ADF runtime in the authoring environment).
> JDeveloper generates the REST descriptors from a wizard; this folder contains the exact resource design to enter into it.
> Menu names and generated file names differ by JDeveloper version - check Oracle's documentation for your release
> ("Developing Fusion Web Applications with Oracle ADF" -> *Using ADF Business Components REST Services*). *(unverified)*

## Resource -> View Object -> Application Module mapping

| REST resource | Backing VO instance | Application Module | Exposed attributes | Child resources |
|---|---|---|---|---|
| `Projects` | `Projects` (ProjectsVO) | ConstructionManagementAppModule | all ProjectsVO attributes | `Employees`, `BudgetLines`, `Invoices` (from view links) |
| `Employees` | `Employees` (EmployeesVO) | same | all EmployeesVO attributes | - |
| `Vendors` | `Vendors` (VendorsVO) | same | all VendorsVO attributes | `Invoices` |
| `BudgetLines` | `BudgetLines` (BudgetLinesVO) | same | all BudgetLinesVO attributes | `Invoices` |
| `Invoices` | `Invoices` (InvoicesVO) | same | all InvoicesVO attributes | - |

Each REST request borrows an Application Module instance, executes the VO operation (query / create / update / remove),
runs Entity Object validation, and commits or rolls back that AM's transaction before returning. A validation failure in
`validateEntity()` therefore produces an error response and no committed change.

## Procedure
1. In the web project (WAR) that depends on the Model project, enable ADF Business Components REST and create the
   resource configuration with the five resources above (resource name = table above, backing VO instance, selected
   attributes only, "child resources" from the view links).
2. Pick a REST version string (the Postman environment assumes `11.1.1.7`; adjust `adfBaseUrl` if yours differs).
3. Deploy to Integrated/Standalone WebLogic with a data source `jdbc/ConstructionDS`.
4. Endpoint shape (Oracle-documented pattern, unverified here):
   `http://host:7101/<context-root>/rest/<version>/<Resource>[/<key>]`
   - collection `GET`, single `GET`, `POST` (create), `PATCH` (partial update), `DELETE`;
   - query: `?q=Status=ACTIVE`, `?limit=25&offset=0`, `?orderBy=ProjectCode`, `?fields=ProjectCode,ProjectName`.
5. Run the Postman collection (`/postman`) - folders 1-5, 8-11 target these endpoints. Because the real status codes of
   ADF validation failures were never observed, those requests assert "any 4xx"; tighten them after the first real run.

## ADF BC REST vs. the custom Jersey endpoints
| | ADF BC REST (`/adf-rest-services`) | Jersey/JAX-RS (`/jersey-api`) |
|---|---|---|
| Purpose | Standard CRUD over the data model | Logic that is not row-oriented CRUD (aggregate financial summary, per-project employee view) |
| Where logic lives | Entity Objects (validation), View Objects (queries/filters), AM (transaction) | Service layer + PL/SQL package |
| Code you write | Mostly declarative (VO/EO definitions + a few Java validators) | Resources, services, repositories in Java |
| Data access | ADF BC runtime, BC4J caching and locking | Hand-written JDBC / `CallableStatement` |
| Use it when | Resource maps 1:1 to a table/VO | Result is computed, joined or aggregated |

The Jersey module deliberately does **not** re-implement CRUD.
