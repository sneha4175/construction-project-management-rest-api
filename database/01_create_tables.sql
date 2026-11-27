-- =============================================================================
-- 01_create_tables.sql  -  Construction Project Management: tables, sequences
-- Target: Oracle Database 19c / 21c / 23ai Free. Run as the application schema owner.
--
-- TABLE PURPOSES / RELATIONSHIPS
--   PROJECTS      A construction project. Root of the model.
--   EMPLOYEES     Staff. Optionally assigned to ONE project (project_id nullable).
--                 PROJECTS 1 --- 0..N EMPLOYEES
--   VENDORS       External suppliers/contractors that submit invoices.
--   BUDGET_LINES  Cost categories (cost_code) with an allocated amount per project.
--                 PROJECTS 1 --- 0..N BUDGET_LINES
--   INVOICES      Vendor invoices charged to one budget line of one project.
--                 PROJECTS 1 --- 0..N INVOICES, VENDORS 1 --- 0..N INVOICES,
--                 BUDGET_LINES 1 --- 0..N INVOICES
--
-- Keys, FKs, CHECKs and indexes are added in 02_constraints_indexes.sql.
-- =============================================================================

-- Sequences start at 1000 so that the explicit IDs in sample data (101..499)
-- never collide with generated IDs.
CREATE SEQUENCE projects_seq     START WITH 1000 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE employees_seq    START WITH 1000 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE vendors_seq      START WITH 1000 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE budget_lines_seq START WITH 1000 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE invoices_seq     START WITH 1000 INCREMENT BY 1 NOCACHE;

CREATE TABLE projects (
  project_id    NUMBER(10)     NOT NULL,
  project_code  VARCHAR2(30)   NOT NULL,
  project_name  VARCHAR2(200)  NOT NULL,
  description   VARCHAR2(2000),
  location      VARCHAR2(300),
  start_date    DATE,
  end_date      DATE,
  status        VARCHAR2(20)   DEFAULT 'PLANNED' NOT NULL,
  created_at    TIMESTAMP      DEFAULT SYSTIMESTAMP NOT NULL
);

CREATE TABLE employees (
  employee_id        NUMBER(10)    NOT NULL,
  employee_number    VARCHAR2(30)  NOT NULL,
  first_name         VARCHAR2(100) NOT NULL,
  last_name          VARCHAR2(100) NOT NULL,
  email              VARCHAR2(254) NOT NULL,
  job_title          VARCHAR2(100),
  department         VARCHAR2(100),
  project_id         NUMBER(10),
  employment_status  VARCHAR2(20)  DEFAULT 'ACTIVE' NOT NULL,
  created_at         TIMESTAMP     DEFAULT SYSTIMESTAMP NOT NULL
);

CREATE TABLE vendors (
  vendor_id    NUMBER(10)    NOT NULL,
  vendor_code  VARCHAR2(30)  NOT NULL,
  vendor_name  VARCHAR2(200) NOT NULL,
  email        VARCHAR2(254) NOT NULL,
  phone        VARCHAR2(30),
  status       VARCHAR2(20)  DEFAULT 'ACTIVE' NOT NULL,
  created_at   TIMESTAMP     DEFAULT SYSTIMESTAMP NOT NULL
);

CREATE TABLE budget_lines (
  budget_line_id    NUMBER(10)    NOT NULL,
  project_id        NUMBER(10)    NOT NULL,
  cost_code         VARCHAR2(30)  NOT NULL,
  description       VARCHAR2(500),
  allocated_amount  NUMBER(15,2)  NOT NULL,
  created_at        TIMESTAMP     DEFAULT SYSTIMESTAMP NOT NULL
);

CREATE TABLE invoices (
  invoice_id      NUMBER(10)    NOT NULL,
  project_id      NUMBER(10)    NOT NULL,
  vendor_id       NUMBER(10)    NOT NULL,
  budget_line_id  NUMBER(10)    NOT NULL,
  invoice_number  VARCHAR2(50)  NOT NULL,
  invoice_date    DATE          NOT NULL,
  due_date        DATE          NOT NULL,
  amount          NUMBER(15,2)  NOT NULL,
  status          VARCHAR2(20)  DEFAULT 'DRAFT' NOT NULL,
  created_at      TIMESTAMP     DEFAULT SYSTIMESTAMP NOT NULL
);

-- Primary keys (kept with the tables so the PK triggers below can reference them)
ALTER TABLE projects     ADD CONSTRAINT pk_projects     PRIMARY KEY (project_id);
ALTER TABLE employees    ADD CONSTRAINT pk_employees    PRIMARY KEY (employee_id);
ALTER TABLE vendors      ADD CONSTRAINT pk_vendors      PRIMARY KEY (vendor_id);
ALTER TABLE budget_lines ADD CONSTRAINT pk_budget_lines PRIMARY KEY (budget_line_id);
ALTER TABLE invoices     ADD CONSTRAINT pk_invoices     PRIMARY KEY (invoice_id);

-- Primary-key population: only when the caller did not supply an ID. A trigger
-- (rather than an identity column) is used so ADF BC's DBSequence type works.
CREATE OR REPLACE TRIGGER trg_projects_pk BEFORE INSERT ON projects FOR EACH ROW
BEGIN
  IF :NEW.project_id IS NULL THEN :NEW.project_id := projects_seq.NEXTVAL; END IF;
END;
/
CREATE OR REPLACE TRIGGER trg_employees_pk BEFORE INSERT ON employees FOR EACH ROW
BEGIN
  IF :NEW.employee_id IS NULL THEN :NEW.employee_id := employees_seq.NEXTVAL; END IF;
END;
/
CREATE OR REPLACE TRIGGER trg_vendors_pk BEFORE INSERT ON vendors FOR EACH ROW
BEGIN
  IF :NEW.vendor_id IS NULL THEN :NEW.vendor_id := vendors_seq.NEXTVAL; END IF;
END;
/
CREATE OR REPLACE TRIGGER trg_budget_lines_pk BEFORE INSERT ON budget_lines FOR EACH ROW
BEGIN
  IF :NEW.budget_line_id IS NULL THEN :NEW.budget_line_id := budget_lines_seq.NEXTVAL; END IF;
END;
/
CREATE OR REPLACE TRIGGER trg_invoices_pk BEFORE INSERT ON invoices FOR EACH ROW
BEGIN
  IF :NEW.invoice_id IS NULL THEN :NEW.invoice_id := invoices_seq.NEXTVAL; END IF;
END;
/
