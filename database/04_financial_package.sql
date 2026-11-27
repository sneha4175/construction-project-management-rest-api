-- =============================================================================
-- 04_financial_package.sql
--   * PROJECT_FINANCE_PKG  - single source of truth for financial calculations
--   * TRG_INVOICES_BUDGET_CHECK - DB safeguard: an invoice cannot be APPROVED/PAID
--                                 if approved+paid spend would exceed its budget line.
-- "Approved expenditure" = invoices with status APPROVED or PAID.
-- =============================================================================
CREATE OR REPLACE PACKAGE project_finance_pkg AS
  -- Application error numbers (surface in JDBC as SQLException.getErrorCode() = 20001 ...)
  c_err_project_not_found  CONSTANT PLS_INTEGER := -20001;
  c_err_invalid_argument   CONSTANT PLS_INTEGER := -20002;
  c_err_budget_line_missing CONSTANT PLS_INTEGER := -20003;
  c_err_budget_exceeded    CONSTANT PLS_INTEGER := -20010;

  /* Financial summary for one project. All amounts are never NULL (0 when no data).
     p_invoice_count counts ALL invoices of the project (any status). */
  PROCEDURE get_project_financial_summary (
    p_project_id             IN  NUMBER,
    p_project_code           OUT VARCHAR2,
    p_project_name           OUT VARCHAR2,
    p_total_budget           OUT NUMBER,
    p_approved_invoice_total OUT NUMBER,
    p_remaining_budget       OUT NUMBER,
    p_invoice_count          OUT NUMBER
  );

  /* Remaining allocation of a budget line = allocated - (APPROVED+PAID invoices),
     optionally ignoring one invoice (used when re-evaluating that invoice). */
  FUNCTION get_budget_line_remaining (
    p_budget_line_id     IN NUMBER,
    p_exclude_invoice_id IN NUMBER DEFAULT NULL
  ) RETURN NUMBER;

  /* Raises -20010 when approved+paid spend on the budget line exceeds its allocation.
     Locks the budget line row so concurrent approvals are serialised. */
  PROCEDURE assert_budget_line_not_exceeded (p_budget_line_id IN NUMBER);
END project_finance_pkg;
/

CREATE OR REPLACE PACKAGE BODY project_finance_pkg AS

  PROCEDURE get_project_financial_summary (
    p_project_id             IN  NUMBER,
    p_project_code           OUT VARCHAR2,
    p_project_name           OUT VARCHAR2,
    p_total_budget           OUT NUMBER,
    p_approved_invoice_total OUT NUMBER,
    p_remaining_budget       OUT NUMBER,
    p_invoice_count          OUT NUMBER
  ) IS
  BEGIN
    IF p_project_id IS NULL OR p_project_id <= 0 THEN
      RAISE_APPLICATION_ERROR(c_err_invalid_argument, 'Project id must be a positive number.');
    END IF;

    -- Project header; unknown id -> NO_DATA_FOUND -> -20001
    SELECT p.project_code, p.project_name
      INTO p_project_code, p_project_name
      FROM projects p
     WHERE p.project_id = p_project_id;

    -- Total allocated budget; SUM over zero rows is NULL, so NVL to 0.
    SELECT NVL(SUM(b.allocated_amount), 0)
      INTO p_total_budget
      FROM budget_lines b
     WHERE b.project_id = p_project_id;

    -- Approved/paid spend and total invoice count in one pass (COUNT never NULL).
    SELECT NVL(SUM(CASE WHEN i.status IN ('APPROVED','PAID') THEN i.amount END), 0),
           COUNT(*)
      INTO p_approved_invoice_total, p_invoice_count
      FROM invoices i
     WHERE i.project_id = p_project_id;

    p_remaining_budget := p_total_budget - p_approved_invoice_total;
  EXCEPTION
    WHEN NO_DATA_FOUND THEN
      RAISE_APPLICATION_ERROR(c_err_project_not_found, 'Project ' || p_project_id || ' not found.');
    -- Application errors (-20xxx) raised above propagate unchanged. Any other
    -- database error also propagates; the Java layer logs it and returns a generic 500.
  END get_project_financial_summary;

  FUNCTION get_budget_line_remaining (
    p_budget_line_id     IN NUMBER,
    p_exclude_invoice_id IN NUMBER DEFAULT NULL
  ) RETURN NUMBER IS
    l_allocated NUMBER;
    l_spent     NUMBER;
  BEGIN
    SELECT allocated_amount INTO l_allocated
      FROM budget_lines WHERE budget_line_id = p_budget_line_id;

    SELECT NVL(SUM(amount), 0) INTO l_spent
      FROM invoices
     WHERE budget_line_id = p_budget_line_id
       AND status IN ('APPROVED','PAID')
       AND (p_exclude_invoice_id IS NULL OR invoice_id <> p_exclude_invoice_id);

    RETURN l_allocated - l_spent;
  EXCEPTION
    WHEN NO_DATA_FOUND THEN
      RAISE_APPLICATION_ERROR(c_err_budget_line_missing, 'Budget line ' || p_budget_line_id || ' not found.');
  END get_budget_line_remaining;

  PROCEDURE assert_budget_line_not_exceeded (p_budget_line_id IN NUMBER) IS
    l_allocated NUMBER;
  BEGIN
    -- Row lock serialises concurrent approvals against the same budget line.
    SELECT allocated_amount INTO l_allocated
      FROM budget_lines WHERE budget_line_id = p_budget_line_id FOR UPDATE;

    IF get_budget_line_remaining(p_budget_line_id) < 0 THEN
      RAISE_APPLICATION_ERROR(c_err_budget_exceeded,
        'Approved invoices would exceed the allocated amount of budget line ' || p_budget_line_id || '.');
    END IF;
  EXCEPTION
    WHEN NO_DATA_FOUND THEN
      RAISE_APPLICATION_ERROR(c_err_budget_line_missing, 'Budget line ' || p_budget_line_id || ' not found.');
  END assert_budget_line_not_exceeded;

END project_finance_pkg;
/

-- A COMPOUND trigger avoids ORA-04091 (mutating table): rows are collected in
-- AFTER EACH ROW and checked once in AFTER STATEMENT, where INVOICES is queryable.
CREATE OR REPLACE TRIGGER trg_invoices_budget_check
FOR INSERT OR UPDATE OF status, amount, budget_line_id ON invoices
COMPOUND TRIGGER
  TYPE t_id_set IS TABLE OF PLS_INTEGER INDEX BY PLS_INTEGER;
  g_lines t_id_set;

  AFTER EACH ROW IS
  BEGIN
    IF :NEW.status IN ('APPROVED','PAID') THEN
      g_lines(:NEW.budget_line_id) := 1;
    END IF;
  END AFTER EACH ROW;

  AFTER STATEMENT IS
    l_id PLS_INTEGER;
  BEGIN
    l_id := g_lines.FIRST;
    WHILE l_id IS NOT NULL LOOP
      project_finance_pkg.assert_budget_line_not_exceeded(l_id);
      l_id := g_lines.NEXT(l_id);
    END LOOP;
    g_lines.DELETE;
  END AFTER STATEMENT;
END trg_invoices_budget_check;
/
