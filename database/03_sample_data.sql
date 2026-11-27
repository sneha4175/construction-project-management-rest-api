-- =============================================================================
-- 03_sample_data.sql  -  Deterministic sample data (explicit IDs)
-- Project 101: 4 budget lines (total 500,000), 6 invoices.
--   APPROVED/PAID = 80,000 + 60,000 + 45,000 = 185,000  -> remaining 315,000
-- Project 102: has a budget but no invoices.   Project 103: no budget, no invoices.
-- =============================================================================
INSERT INTO projects (project_id, project_code, project_name, description, location, start_date, end_date, status)
VALUES (101, 'TOR-2026-001', 'Commercial Building Project', 'Mid-rise commercial building', 'Toronto, ON', DATE '2026-01-15', DATE '2027-06-30', 'ACTIVE');
INSERT INTO projects (project_id, project_code, project_name, description, location, start_date, end_date, status)
VALUES (102, 'OTT-2026-002', 'Bridge Rehabilitation', 'Rehabilitation of a municipal bridge', 'Ottawa, ON', DATE '2026-03-01', DATE '2026-11-30', 'PLANNED');
INSERT INTO projects (project_id, project_code, project_name, description, location, start_date, end_date, status)
VALUES (103, 'HAM-2026-003', 'Warehouse Fit-out', 'Interior fit-out', 'Hamilton, ON', NULL, NULL, 'PLANNED');

INSERT INTO employees (employee_id, employee_number, first_name, last_name, email, job_title, department, project_id, employment_status)
VALUES (1, 'EMP-0001', 'Priya', 'Sharma', 'priya.sharma@example.com', 'Project Manager', 'Management', 101, 'ACTIVE');
INSERT INTO employees (employee_id, employee_number, first_name, last_name, email, job_title, department, project_id, employment_status)
VALUES (2, 'EMP-0002', 'Daniel', 'Okafor', 'daniel.okafor@example.com', 'Site Engineer', 'Engineering', 101, 'ACTIVE');
INSERT INTO employees (employee_id, employee_number, first_name, last_name, email, job_title, department, project_id, employment_status)
VALUES (3, 'EMP-0003', 'Mei', 'Chen', 'mei.chen@example.com', 'Quantity Surveyor', 'Finance', 101, 'ON_LEAVE');
INSERT INTO employees (employee_id, employee_number, first_name, last_name, email, job_title, department, project_id, employment_status)
VALUES (4, 'EMP-0004', 'Lucas', 'Tremblay', 'lucas.tremblay@example.com', 'Foreman', 'Operations', 102, 'ACTIVE');
INSERT INTO employees (employee_id, employee_number, first_name, last_name, email, job_title, department, project_id, employment_status)
VALUES (5, 'EMP-0005', 'Amara', 'Singh', 'amara.singh@example.com', 'Safety Officer', 'HSE', NULL, 'ACTIVE');

INSERT INTO vendors (vendor_id, vendor_code, vendor_name, email, phone, status)
VALUES (201, 'VEN-CONC', 'Northern Concrete Ltd', 'billing@northernconcrete.example.com', '416-555-0101', 'ACTIVE');
INSERT INTO vendors (vendor_id, vendor_code, vendor_name, email, phone, status)
VALUES (202, 'VEN-STEEL', 'Lakeshore Steel Inc', 'ar@lakeshoresteel.example.com', '905-555-0102', 'ACTIVE');
INSERT INTO vendors (vendor_id, vendor_code, vendor_name, email, phone, status)
VALUES (203, 'VEN-ELEC', 'BrightWire Electrical', 'accounts@brightwire.example.com', '613-555-0103', 'ACTIVE');

INSERT INTO budget_lines (budget_line_id, project_id, cost_code, description, allocated_amount) VALUES (301, 101, 'CIV-100', 'Concrete and civil works', 200000.00);
INSERT INTO budget_lines (budget_line_id, project_id, cost_code, description, allocated_amount) VALUES (302, 101, 'STR-200', 'Structural steel',         150000.00);
INSERT INTO budget_lines (budget_line_id, project_id, cost_code, description, allocated_amount) VALUES (303, 101, 'ELE-300', 'Electrical',               100000.00);
INSERT INTO budget_lines (budget_line_id, project_id, cost_code, description, allocated_amount) VALUES (304, 101, 'LAB-400', 'Site labour',               50000.00);
INSERT INTO budget_lines (budget_line_id, project_id, cost_code, description, allocated_amount) VALUES (305, 102, 'BRG-100', 'Bridge deck repair',       120000.00);

INSERT INTO invoices (invoice_id, project_id, vendor_id, budget_line_id, invoice_number, invoice_date, due_date, amount, status)
VALUES (401, 101, 201, 301, 'NC-1001', DATE '2026-02-10', DATE '2026-03-10', 80000.00, 'APPROVED');
INSERT INTO invoices (invoice_id, project_id, vendor_id, budget_line_id, invoice_number, invoice_date, due_date, amount, status)
VALUES (402, 101, 202, 302, 'LS-2001', DATE '2026-02-20', DATE '2026-03-20', 60000.00, 'APPROVED');
INSERT INTO invoices (invoice_id, project_id, vendor_id, budget_line_id, invoice_number, invoice_date, due_date, amount, status)
VALUES (403, 101, 203, 303, 'BW-3001', DATE '2026-03-05', DATE '2026-04-05', 45000.00, 'PAID');
INSERT INTO invoices (invoice_id, project_id, vendor_id, budget_line_id, invoice_number, invoice_date, due_date, amount, status)
VALUES (404, 101, 201, 301, 'NC-1002', DATE '2026-04-01', DATE '2026-05-01', 20000.00, 'SUBMITTED');
INSERT INTO invoices (invoice_id, project_id, vendor_id, budget_line_id, invoice_number, invoice_date, due_date, amount, status)
VALUES (405, 101, 203, 304, 'BW-3002', DATE '2026-04-10', DATE '2026-05-10', 15000.00, 'DRAFT');
INSERT INTO invoices (invoice_id, project_id, vendor_id, budget_line_id, invoice_number, invoice_date, due_date, amount, status)
VALUES (406, 101, 202, 302, 'LS-2002', DATE '2026-04-12', DATE '2026-05-12', 30000.00, 'REJECTED');

COMMIT;
