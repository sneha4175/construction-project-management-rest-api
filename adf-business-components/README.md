# ADF Business Components - design and JDeveloper implementation guide

> **STATUS: NOT IMPLEMENTED IN XML, NOT EXECUTED.**
> The authoring environment had no Oracle JDeveloper and no ADF runtime/libraries. Per the project brief, no fake ADF
> classes or hand-guessed `.xml` descriptors are included. This document is the exact specification to build the model in
> JDeveloper. Everything marked *(unverified)* is written from Oracle's documented behaviour and has **not** been run.
>
> What *is* implemented and tested: [`business-rules/`](business-rules) - a plain-Java library (no ADF dependency)
> holding every validation rule. The Entity Objects below call it, so rules live in the business layer once.

## 1. Prerequisites
| Item | Version (documented pairing) |
|---|---|
| Oracle JDeveloper with ADF | 12.2.1.4 (Java 8) - javax.* namespace, matches this repo's javax-only dependencies |
| Oracle Database | 19c / 21c / 23ai (schema from `/database`) |
| WebLogic (integrated or standalone) | 12.2.1.4 |

Do not mix Jakarta (`jakarta.*`, Jersey 3.x) artifacts into the ADF workspace.

## 2. Create the workspace
1. `File > New > Application > Fusion Web Application (ADF)` named `ConstructionManagement` (any ADF app template that gives a **Model** project plus a web project).
2. Create a Database Connection to the schema created by `database/run_all.sql`.
3. Add `business-rules` to the Model project: either add `adf-business-components/business-rules/target/business-rules-1.0.0-SNAPSHOT.jar` as a library (build with `mvn -pl adf-business-components/business-rules package`) or copy the package `com.constructionmgmt.rules`.
4. Model project: set the compile target to Java 8.

## 3. Entity Objects (`Model > New > Business Components from Tables`)
Create one EO per table, package `com.constructionmgmt.model.entity`. Generate the **EntityImpl** class for each (needed for `validateEntity`).

| EO | Table | Primary key | Alternate (unique) keys | Notes |
|---|---|---|---|---|
| `ProjectEO` | PROJECTS | `ProjectId` - type `DBSequence` (trigger/sequence populates it) | `ProjectCode` | `Status` default `PLANNED` |
| `EmployeeEO` | EMPLOYEES | `EmployeeId` - `DBSequence` | `EmployeeNumber` | `ProjectId` optional |
| `VendorEO` | VENDORS | `VendorId` - `DBSequence` | `VendorCode` | |
| `BudgetLineEO` | BUDGET_LINES | `BudgetLineId` - `DBSequence` | (`ProjectId`,`CostCode`) | `AllocatedAmount` type `BigDecimal`, scale 2 |
| `InvoiceEO` | INVOICES | `InvoiceId` - `DBSequence` | (`VendorId`,`InvoiceNumber`) | `Amount` `BigDecimal` |

Set `Mandatory = true` on every attribute that is `NOT NULL` in the table. Set **Refresh After Insert** on `CreatedAt`
(DB default) and make it read-only.

### Declarative validation (Entity > Business Rules)
| Rule | Where |
|---|---|
| Unique `ProjectCode`, `EmployeeNumber`, `VendorCode`, (`ProjectId`,`CostCode`), (`VendorId`,`InvoiceNumber`) | **Key Exists** validator (or rely on the DB unique key; the DB constraint is the final safeguard) |
| Status lists | **List** validator on `Status` / `EmploymentStatus`, values from `Statuses.java` |
| `AllocatedAmount > 0`, `Amount > 0` | **Compare** validator (`> 0`) |

### Programmatic validation (delegates to the tested library)
In each `...EOImpl.validateEntity()` call the matching rule class and translate `BusinessRuleException` into
`oracle.jbo.JboException`. Pattern *(unverified - compile in JDeveloper)*:

```java
// ProjectEOImpl.java
@Override
protected void validateEntity() {
    super.validateEntity();
    try {
        ProjectRules.validate(getProjectCode(), getProjectName(),
            toLocalDate(getStartDate()), toLocalDate(getEndDate()), getStatus());
    } catch (BusinessRuleException e) {
        throw new JboException(e.getMessage());
    }
}
private static java.time.LocalDate toLocalDate(oracle.jbo.domain.Date d) {
    return d == null ? null : d.dateValue().toLocalDate();   // dateValue() -> java.sql.Date
}
```
`EmployeeEOImpl` -> `EmployeeRules.validate(..., projectExistsPredicate)`; the predicate can use the `Project` association
accessor (`getProject() != null`) or a DB lookup. `VendorEOImpl` -> `VendorRules`; `BudgetLineEOImpl` -> `BudgetRules`.

`InvoiceEOImpl.validateEntity()`:
1. `InvoiceRules.validate(...)` (existence predicates via association accessors, amounts, dates, status).
2. On create: `InvoiceRules.validateInitialStatus(getStatus())`.
3. On update where `Status` changed: `InvoiceRules.validateTransition(oldStatus, newStatus)`
   (old value via `getPostedAttribute(STATUS)`).
4. When the new status is `APPROVED` (or `PAID`): ask **the database** for the remaining allocation rather than recomputing
   it - call `PROJECT_FINANCE_PKG.GET_BUDGET_LINE_REMAINING(budgetLineId, invoiceId)` through
   `getDBTransaction().createCallableStatement(...)`, then
   `InvoiceRules.validateApproval(allocated, allocated - remaining, amount)` (or simply check `remaining >= amount`).
   The compound trigger `TRG_INVOICES_BUDGET_CHECK` remains as the concurrency-safe backstop.

## 4. Entity Associations (non-composition, no cascade delete - the DB restricts deletes)
| Association | Source (1) -> Destination (0..*) | Join |
|---|---|---|
| `ProjectEmployeeAssoc` | ProjectEO -> EmployeeEO | `ProjectId` |
| `ProjectBudgetLineAssoc` | ProjectEO -> BudgetLineEO | `ProjectId` |
| `ProjectInvoiceAssoc` | ProjectEO -> InvoiceEO | `ProjectId` |
| `VendorInvoiceAssoc` | VendorEO -> InvoiceEO | `VendorId` |
| `BudgetLineInvoiceAssoc` | BudgetLineEO -> InvoiceEO | `BudgetLineId` |

Expose accessors on both ends. (Note: the DB additionally guarantees an invoice's budget line belongs to the invoice's
project via a composite FK - see `fk_invoices_budget_line`.)

## 5. View Objects (`New > View Object`, entity-based, package `...model.view`)
Expose only the attributes the API needs; leave `CreatedAt` read-only or out.

| VO | Entity | Exposed attributes | View criteria / bind variables | Order by |
|---|---|---|---|---|
| `ProjectsVO` | ProjectEO | ProjectId, ProjectCode, ProjectName, Description, Location, StartDate, EndDate, Status | `ByStatus` (Status), `ByCode` (ProjectCode) | ProjectCode |
| `EmployeesVO` | EmployeeEO | EmployeeId, EmployeeNumber, FirstName, LastName, Email, JobTitle, Department, ProjectId, EmploymentStatus | `ByProject`, `ByStatus` | LastName, FirstName |
| `VendorsVO` | VendorEO | VendorId, VendorCode, VendorName, Email, Phone, Status | `ByStatus` | VendorName |
| `BudgetLinesVO` | BudgetLineEO | BudgetLineId, ProjectId, CostCode, Description, AllocatedAmount | `ByProject` | CostCode |
| `InvoicesVO` | InvoiceEO | InvoiceId, ProjectId, VendorId, BudgetLineId, InvoiceNumber, InvoiceDate, DueDate, Amount, Status | `ByProject`, `ByVendor`, `ByStatus` | InvoiceDate |

Set **Access Mode: Range Paging** on the collection VOs so REST `limit`/`offset` paging runs in the database. Mark each
VO's updatable attributes so PATCH works; keep PK attributes read-only on update.

## 6. View Links (parent -> child)
`ProjectEmployeesVL` (ProjectsVO->EmployeesVO), `ProjectBudgetLinesVL` (ProjectsVO->BudgetLinesVO),
`ProjectInvoicesVL` (ProjectsVO->InvoicesVO), `VendorInvoicesVL` (VendorsVO->InvoicesVO),
`BudgetLineInvoicesVL` (BudgetLinesVO->InvoicesVO). Each is based on the matching entity association.

## 7. Application Module `ConstructionManagementAppModule`
Package `com.constructionmgmt.model`. Data model instances (names are what the REST layer will expose):
`Projects`, `Employees`, `Vendors`, `BudgetLines`, `Invoices`, plus the nested detail instances created from the view
links under `Projects` (`Employees`, `BudgetLines`, `Invoices`) and under `Vendors` / `BudgetLines` (`Invoices`).

Responsibilities: owns the DB transaction (one `DBTransaction`, commit/rollback), hosts the VO instances, provides the
unit of work behind each REST request. Configuration: point `ConstructionManagementAppModuleLocal` at the JNDI data
source (e.g. `jdbc/ConstructionDS`, the same one the Jersey module uses).

Optionally add a client-interface method `getProjectFinancialSummary(Long projectId)` that calls
`PROJECT_FINANCE_PKG` - not required, since the Jersey endpoint covers it.

## 8. Test the model before adding REST
Use **AM Tester** (`right-click AM > Run`): create a project, a budget line, a vendor, an invoice; confirm each
validation message from section 3; approve an over-budget invoice and confirm it is rejected. Record the results here
once done - none have been run yet.
