-- =============================================================================
-- tests/database/db_tests.sql  -  Constraint, integrity and PL/SQL tests
-- Run AFTER database/run_all.sql, as the schema owner:   @tests/database/db_tests.sql
-- Output: PASS/FAIL line per test and a summary. All changes are rolled back.
-- STATUS: written but NOT executed in the authoring environment (no Oracle available).
-- =============================================================================
SET SERVEROUTPUT ON SIZE UNLIMITED
SET DEFINE OFF

DECLARE
  g_pass PLS_INTEGER := 0;
  g_fail PLS_INTEGER := 0;
  l_code VARCHAR2(100); l_name VARCHAR2(300);
  l_total NUMBER; l_approved NUMBER; l_remaining NUMBER; l_count NUMBER;
  l_n NUMBER;

  PROCEDURE report(p_name VARCHAR2, p_ok BOOLEAN, p_detail VARCHAR2 DEFAULT NULL) IS
  BEGIN
    IF p_ok THEN g_pass := g_pass + 1; DBMS_OUTPUT.PUT_LINE('PASS  ' || p_name);
    ELSE g_fail := g_fail + 1; DBMS_OUTPUT.PUT_LINE('FAIL  ' || p_name || ' ' || p_detail); END IF;
  END;

  -- Executes p_sql and expects it to fail with exactly ORA-p_code (p_code given as the negative SQLCODE).
  PROCEDURE expect_error(p_name VARCHAR2, p_sql VARCHAR2, p_code PLS_INTEGER) IS
  BEGIN
    SAVEPOINT before_stmt;
    EXECUTE IMMEDIATE p_sql;
    ROLLBACK TO before_stmt;
    report(p_name, FALSE, '(statement succeeded; expected ORA' || p_code || ')');
  EXCEPTION WHEN OTHERS THEN
    ROLLBACK TO before_stmt;
    report(p_name, SQLCODE = p_code, '(got SQLCODE ' || SQLCODE || ', expected ' || p_code || ')');
  END;

  PROCEDURE expect_number(p_name VARCHAR2, p_actual NUMBER, p_expected NUMBER) IS
  BEGIN
    report(p_name, p_actual = p_expected, '(got ' || p_actual || ', expected ' || p_expected || ')');
  END;

BEGIN
  -- ---------------- PRIMARY KEY / UNIQUE ----------------
  expect_error('PK: duplicate project_id',
    q'[INSERT INTO projects (project_id, project_code, project_name) VALUES (101, 'X-PK', 'Dup PK')]', -1);
  expect_error('UQ: duplicate project_code',
    q'[INSERT INTO projects (project_code, project_name) VALUES ('TOR-2026-001', 'Dup code')]', -1);
  expect_error('UQ: duplicate employee_number',
    q'[INSERT INTO employees (employee_number, first_name, last_name, email) VALUES ('EMP-0001','A','B','a@b.co')]', -1);
  expect_error('UQ: duplicate vendor_code',
    q'[INSERT INTO vendors (vendor_code, vendor_name, email) VALUES ('VEN-CONC','Dup','d@v.co')]', -1);
  expect_error('UQ: duplicate cost_code within project',
    q'[INSERT INTO budget_lines (project_id, cost_code, allocated_amount) VALUES (101,'CIV-100',10)]', -1);
  expect_error('UQ: vendor cannot reuse invoice number',
    q'[INSERT INTO invoices (project_id,vendor_id,budget_line_id,invoice_number,invoice_date,due_date,amount)
       VALUES (101,201,301,'NC-1001',DATE '2026-05-01',DATE '2026-06-01',10)]', -1);

  -- ---------------- FOREIGN KEYS ----------------
  expect_error('FK: employee -> missing project',
    q'[INSERT INTO employees (employee_number, first_name, last_name, email, project_id) VALUES ('E-FK','A','B','a@b.co',9999)]', -2291);
  expect_error('FK: budget line -> missing project',
    q'[INSERT INTO budget_lines (project_id, cost_code, allocated_amount) VALUES (9999,'Z-1',10)]', -2291);
  expect_error('FK: invoice -> missing vendor',
    q'[INSERT INTO invoices (project_id,vendor_id,budget_line_id,invoice_number,invoice_date,due_date,amount)
       VALUES (101,9999,301,'FK-1',DATE '2026-05-01',DATE '2026-06-01',10)]', -2291);
  expect_error('FK: invoice -> missing budget line',
    q'[INSERT INTO invoices (project_id,vendor_id,budget_line_id,invoice_number,invoice_date,due_date,amount)
       VALUES (101,201,9999,'FK-2',DATE '2026-05-01',DATE '2026-06-01',10)]', -2291);
  expect_error('FK: invoice budget line belongs to a DIFFERENT project',
    q'[INSERT INTO invoices (project_id,vendor_id,budget_line_id,invoice_number,invoice_date,due_date,amount)
       VALUES (102,201,301,'FK-3',DATE '2026-05-01',DATE '2026-06-01',10)]', -2291);
  expect_error('FK: cannot delete project that has budget lines/invoices',
    q'[DELETE FROM projects WHERE project_id = 101]', -2292);
  expect_error('FK: cannot delete vendor that has invoices',
    q'[DELETE FROM vendors WHERE vendor_id = 201]', -2292);

  -- ON DELETE SET NULL: deleting project 103 (no budget/invoices) is allowed; employees are un-assigned
  SAVEPOINT before_delete;
  INSERT INTO employees (employee_id, employee_number, first_name, last_name, email, project_id)
    VALUES (9001, 'E-TMP', 'Tmp', 'Worker', 'tmp@x.co', 103);
  DELETE FROM projects WHERE project_id = 103;
  SELECT COUNT(*) INTO l_n FROM employees WHERE employee_id = 9001 AND project_id IS NULL;
  expect_number('FK: deleting a project un-assigns its employees (SET NULL)', l_n, 1);
  ROLLBACK TO before_delete;

  -- ---------------- CHECK / NOT NULL ----------------
  expect_error('CK: invalid project status',
    q'[INSERT INTO projects (project_code, project_name, status) VALUES ('CK-1','n','DONE')]', -2290);
  expect_error('CK: end_date before start_date',
    q'[INSERT INTO projects (project_code, project_name, start_date, end_date) VALUES ('CK-2','n',DATE '2026-02-01',DATE '2026-01-01')]', -2290);
  expect_error('CK: invalid email (employee)',
    q'[INSERT INTO employees (employee_number, first_name, last_name, email) VALUES ('CK-E','A','B','not-an-email')]', -2290);
  expect_error('CK: invalid email (vendor)',
    q'[INSERT INTO vendors (vendor_code, vendor_name, email) VALUES ('CK-V','n','bad@')]', -2290);
  expect_error('CK: budget amount must be > 0',
    q'[INSERT INTO budget_lines (project_id, cost_code, allocated_amount) VALUES (101,'CK-B',0)]', -2290);
  expect_error('CK: invoice amount must be > 0',
    q'[INSERT INTO invoices (project_id,vendor_id,budget_line_id,invoice_number,invoice_date,due_date,amount)
       VALUES (101,201,301,'CK-I1',DATE '2026-05-01',DATE '2026-06-01',-5)]', -2290);
  expect_error('CK: due date before invoice date',
    q'[INSERT INTO invoices (project_id,vendor_id,budget_line_id,invoice_number,invoice_date,due_date,amount)
       VALUES (101,201,301,'CK-I2',DATE '2026-06-01',DATE '2026-05-01',5)]', -2290);
  expect_error('CK: invalid invoice status',
    q'[INSERT INTO invoices (project_id,vendor_id,budget_line_id,invoice_number,invoice_date,due_date,amount,status)
       VALUES (101,201,301,'CK-I3',DATE '2026-05-01',DATE '2026-06-01',5,'MAYBE')]', -2290);
  expect_error('NN: project_name is mandatory',
    q'[INSERT INTO projects (project_code, project_name) VALUES ('NN-1', NULL)]', -1400);

  -- ---------------- PL/SQL: financial summary ----------------
  project_finance_pkg.get_project_financial_summary(101, l_code, l_name, l_total, l_approved, l_remaining, l_count);
  expect_number('PKG: project 101 total budget',     l_total,     500000);
  expect_number('PKG: project 101 approved+paid',    l_approved,  185000);
  expect_number('PKG: project 101 remaining budget', l_remaining, 315000);
  expect_number('PKG: project 101 invoice count',    l_count,     6);
  report('PKG: project 101 code/name', l_code = 'TOR-2026-001' AND l_name = 'Commercial Building Project');

  project_finance_pkg.get_project_financial_summary(102, l_code, l_name, l_total, l_approved, l_remaining, l_count);
  expect_number('PKG: budget but no invoices -> approved 0', l_approved, 0);
  expect_number('PKG: budget but no invoices -> remaining = total', l_remaining, l_total);
  expect_number('PKG: budget but no invoices -> count 0', l_count, 0);

  project_finance_pkg.get_project_financial_summary(103, l_code, l_name, l_total, l_approved, l_remaining, l_count);
  expect_number('PKG: no budget lines -> total 0 (NULL handled)', l_total, 0);
  expect_number('PKG: no budget lines -> remaining 0', l_remaining, 0);

  BEGIN
    project_finance_pkg.get_project_financial_summary(999999, l_code, l_name, l_total, l_approved, l_remaining, l_count);
    report('PKG: unknown project raises -20001', FALSE, '(no error)');
  EXCEPTION WHEN OTHERS THEN report('PKG: unknown project raises -20001', SQLCODE = -20001, '(got ' || SQLCODE || ')'); END;
  BEGIN
    project_finance_pkg.get_project_financial_summary(-5, l_code, l_name, l_total, l_approved, l_remaining, l_count);
    report('PKG: negative id raises -20002', FALSE, '(no error)');
  EXCEPTION WHEN OTHERS THEN report('PKG: negative id raises -20002', SQLCODE = -20002, '(got ' || SQLCODE || ')'); END;
  BEGIN
    project_finance_pkg.get_project_financial_summary(NULL, l_code, l_name, l_total, l_approved, l_remaining, l_count);
    report('PKG: NULL id raises -20002', FALSE, '(no error)');
  EXCEPTION WHEN OTHERS THEN report('PKG: NULL id raises -20002', SQLCODE = -20002, '(got ' || SQLCODE || ')'); END;

  expect_number('PKG: budget line 301 remaining (200000-80000)', project_finance_pkg.get_budget_line_remaining(301), 120000);
  expect_number('PKG: budget line 301 remaining excluding inv 401', project_finance_pkg.get_budget_line_remaining(301, 401), 200000);

  -- ---------------- Trigger: approval must not exceed budget line ----------------
  -- Line 304 allocation 50,000, nothing approved. Invoice 405 (15,000 DRAFT) can be approved,
  -- but raising its amount above the allocation while APPROVED must fail.
  SAVEPOINT before_approval;
  UPDATE invoices SET status = 'APPROVED' WHERE invoice_id = 405;   -- 15,000 <= 50,000 OK
  SELECT COUNT(*) INTO l_n FROM invoices WHERE invoice_id = 405 AND status = 'APPROVED';
  expect_number('TRG: approving within allocation succeeds', l_n, 1);
  expect_error('TRG: approved amount over allocation is rejected (-20010)',
    q'[UPDATE invoices SET amount = 60000 WHERE invoice_id = 405]', -20010);
  ROLLBACK TO before_approval;

  -- Line 301: 200,000 allocated, 80,000 approved -> a SUBMITTED invoice of 130,000 must not be approvable.
  SAVEPOINT before_big;
  INSERT INTO invoices (invoice_id,project_id,vendor_id,budget_line_id,invoice_number,invoice_date,due_date,amount,status)
    VALUES (9101,101,201,301,'BIG-1',DATE '2026-05-01',DATE '2026-06-01',130000,'SUBMITTED');
  expect_error('TRG: approving invoice that exceeds remaining allocation is rejected',
    q'[UPDATE invoices SET status = 'APPROVED' WHERE invoice_id = 9101]', -20010);
  ROLLBACK TO before_big;

  -- A rejected invoice may exceed the allocation (only approval is restricted)
  SAVEPOINT before_rej;
  INSERT INTO invoices (invoice_id,project_id,vendor_id,budget_line_id,invoice_number,invoice_date,due_date,amount,status)
    VALUES (9102,101,201,301,'BIG-2',DATE '2026-05-01',DATE '2026-06-01',999999,'REJECTED');
  report('TRG: non-approved invoice above allocation is allowed', TRUE);
  ROLLBACK TO before_rej;

  DBMS_OUTPUT.PUT_LINE('-----------------------------------------');
  DBMS_OUTPUT.PUT_LINE('Passed: ' || g_pass || '   Failed: ' || g_fail);
  ROLLBACK;
END;
/
