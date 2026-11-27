-- =============================================================================
-- 02_constraints_indexes.sql  -  UNIQUE, CHECK, FOREIGN KEY constraints, indexes
-- Run after 01_create_tables.sql.
-- =============================================================================

-- ---- UNIQUE ----------------------------------------------------------------
ALTER TABLE projects     ADD CONSTRAINT uq_projects_code      UNIQUE (project_code);
ALTER TABLE employees    ADD CONSTRAINT uq_employees_number   UNIQUE (employee_number);
ALTER TABLE vendors      ADD CONSTRAINT uq_vendors_code       UNIQUE (vendor_code);
-- A cost code is unique within a project.
ALTER TABLE budget_lines ADD CONSTRAINT uq_budget_project_cost UNIQUE (project_id, cost_code);
-- Target of the composite FK from INVOICES (guarantees budget line belongs to the invoice's project).
ALTER TABLE budget_lines ADD CONSTRAINT uq_budget_line_project UNIQUE (budget_line_id, project_id);
-- A vendor cannot submit the same invoice number twice.
ALTER TABLE invoices     ADD CONSTRAINT uq_invoices_vendor_number UNIQUE (vendor_id, invoice_number);

-- ---- CHECK -----------------------------------------------------------------
ALTER TABLE projects ADD CONSTRAINT ck_projects_status
  CHECK (status IN ('PLANNED','ACTIVE','ON_HOLD','COMPLETED','CANCELLED'));
ALTER TABLE projects ADD CONSTRAINT ck_projects_dates
  CHECK (end_date IS NULL OR start_date IS NULL OR end_date >= start_date);
ALTER TABLE projects ADD CONSTRAINT ck_projects_name_not_blank
  CHECK (TRIM(project_name) IS NOT NULL);

ALTER TABLE employees ADD CONSTRAINT ck_employees_status
  CHECK (employment_status IN ('ACTIVE','ON_LEAVE','TERMINATED'));
ALTER TABLE employees ADD CONSTRAINT ck_employees_email
  CHECK (REGEXP_LIKE(email, '^[^@[:space:]]+@[^@[:space:]]+\.[^@[:space:]]+$'));

ALTER TABLE vendors ADD CONSTRAINT ck_vendors_status
  CHECK (status IN ('ACTIVE','INACTIVE','BLOCKED'));
ALTER TABLE vendors ADD CONSTRAINT ck_vendors_email
  CHECK (REGEXP_LIKE(email, '^[^@[:space:]]+@[^@[:space:]]+\.[^@[:space:]]+$'));

ALTER TABLE budget_lines ADD CONSTRAINT ck_budget_amount_positive
  CHECK (allocated_amount > 0);

ALTER TABLE invoices ADD CONSTRAINT ck_invoices_status
  CHECK (status IN ('DRAFT','SUBMITTED','APPROVED','REJECTED','PAID'));
ALTER TABLE invoices ADD CONSTRAINT ck_invoices_amount_positive
  CHECK (amount > 0);
ALTER TABLE invoices ADD CONSTRAINT ck_invoices_dates
  CHECK (due_date >= invoice_date);

-- ---- FOREIGN KEYS ----------------------------------------------------------
-- Deleting a project un-assigns its employees but is blocked while it still has
-- budget lines or invoices (default RESTRICT behaviour).
ALTER TABLE employees ADD CONSTRAINT fk_employees_project
  FOREIGN KEY (project_id) REFERENCES projects (project_id) ON DELETE SET NULL;
ALTER TABLE budget_lines ADD CONSTRAINT fk_budget_project
  FOREIGN KEY (project_id) REFERENCES projects (project_id);
ALTER TABLE invoices ADD CONSTRAINT fk_invoices_project
  FOREIGN KEY (project_id) REFERENCES projects (project_id);
ALTER TABLE invoices ADD CONSTRAINT fk_invoices_vendor
  FOREIGN KEY (vendor_id) REFERENCES vendors (vendor_id);
-- Composite FK: the budget line must exist AND belong to the same project as the invoice.
ALTER TABLE invoices ADD CONSTRAINT fk_invoices_budget_line
  FOREIGN KEY (budget_line_id, project_id) REFERENCES budget_lines (budget_line_id, project_id);

-- ---- INDEXES (Oracle does not auto-index FK columns) ------------------------
CREATE INDEX ix_projects_status        ON projects (status);
CREATE INDEX ix_employees_project      ON employees (project_id);
CREATE INDEX ix_employees_name         ON employees (last_name, first_name);
CREATE INDEX ix_employees_status       ON employees (employment_status);
CREATE INDEX ix_invoices_project       ON invoices (project_id);
CREATE INDEX ix_invoices_budget_line   ON invoices (budget_line_id);
CREATE INDEX ix_invoices_project_status ON invoices (project_id, status);
CREATE INDEX ix_invoices_due_date      ON invoices (due_date);
-- budget_lines(project_id) is covered by uq_budget_project_cost; invoices(vendor_id)
-- is covered by uq_invoices_vendor_number (both lead with the FK column).
