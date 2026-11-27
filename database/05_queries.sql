-- =============================================================================
-- 05_queries.sql  -  Reference queries (bind variables shown as :name)
-- =============================================================================
-- 1. Construction projects (filter by status, newest first)
SELECT project_id, project_code, project_name, location, start_date, end_date, status
  FROM projects WHERE (:status IS NULL OR status = :status) ORDER BY created_at DESC;

-- 2. Employees assigned to a project
SELECT e.employee_id, e.employee_number, e.first_name, e.last_name, e.job_title, e.employment_status
  FROM employees e WHERE e.project_id = :project_id ORDER BY e.last_name, e.first_name;

-- 3. Budget allocations of a project, with approved spend and remaining per line
SELECT b.budget_line_id, b.cost_code, b.description, b.allocated_amount,
       NVL(SUM(CASE WHEN i.status IN ('APPROVED','PAID') THEN i.amount END), 0) AS approved_spend,
       b.allocated_amount - NVL(SUM(CASE WHEN i.status IN ('APPROVED','PAID') THEN i.amount END), 0) AS remaining
  FROM budget_lines b LEFT JOIN invoices i ON i.budget_line_id = b.budget_line_id
 WHERE b.project_id = :project_id
 GROUP BY b.budget_line_id, b.cost_code, b.description, b.allocated_amount
 ORDER BY b.cost_code;

-- 4. Invoices by project and vendor
SELECT i.invoice_id, i.invoice_number, v.vendor_name, b.cost_code, i.invoice_date, i.due_date, i.amount, i.status
  FROM invoices i
  JOIN vendors v      ON v.vendor_id = i.vendor_id
  JOIN budget_lines b ON b.budget_line_id = i.budget_line_id
 WHERE i.project_id = :project_id AND (:vendor_id IS NULL OR i.vendor_id = :vendor_id)
 ORDER BY i.invoice_date;

-- 5-7. Total budget, approved expenditure, remaining budget for every project
SELECT p.project_id, p.project_code,
       NVL(bl.total_budget, 0)                          AS total_budget,
       NVL(iv.approved_total, 0)                        AS approved_invoice_total,
       NVL(bl.total_budget, 0) - NVL(iv.approved_total, 0) AS remaining_budget
  FROM projects p
  LEFT JOIN (SELECT project_id, SUM(allocated_amount) AS total_budget FROM budget_lines GROUP BY project_id) bl
         ON bl.project_id = p.project_id
  LEFT JOIN (SELECT project_id, SUM(amount) AS approved_total FROM invoices
              WHERE status IN ('APPROVED','PAID') GROUP BY project_id) iv
         ON iv.project_id = p.project_id
 ORDER BY p.project_code;
-- NOTE: the API never recomputes this; it calls PROJECT_FINANCE_PKG. This query is for ad-hoc reporting/verification.
