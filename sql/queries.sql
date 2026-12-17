USE payroll_db;

-- ===== 1. Basic queries =====
SELECT * FROM employees ORDER BY basic_salary DESC;
SELECT name, department FROM employees WHERE department = 'Engineering';
SELECT * FROM employees WHERE name LIKE '%Singh%';

-- ===== 2. Aggregates / business analytics =====
SELECT department, COUNT(*) AS employees, ROUND(AVG(basic_salary),2) AS avg_basic
FROM employees GROUP BY department ORDER BY avg_basic DESC;

SELECT pay_month, pay_year, COUNT(*) AS slips,
       SUM(gross) AS total_gross, SUM(total_deductions) AS total_deductions, SUM(net) AS total_net
FROM payroll_records GROUP BY pay_year, pay_month;

-- ===== 3. Joins =====
-- INNER JOIN: every pay slip with the employee's details
SELECT e.emp_id, e.name, e.department, p.pay_month, p.pay_year, p.gross, p.net
FROM employees e INNER JOIN payroll_records p ON p.emp_id = e.emp_id
ORDER BY p.pay_year, p.pay_month, e.emp_id;

-- LEFT JOIN: employees who have NO pay slip yet
SELECT e.emp_id, e.name
FROM employees e LEFT JOIN payroll_records p ON p.emp_id = e.emp_id
WHERE p.record_id IS NULL;

-- Department-wise payroll cost (join + group by)
SELECT e.department, SUM(p.net) AS total_net_paid
FROM employees e JOIN payroll_records p ON p.emp_id = e.emp_id
GROUP BY e.department ORDER BY total_net_paid DESC;

-- ===== 4. Subqueries =====
-- Employees earning more than the average basic salary
SELECT name, basic_salary FROM employees
WHERE basic_salary > (SELECT AVG(basic_salary) FROM employees);

-- Employee(s) with the highest net salary on record
SELECT e.name, p.net, p.pay_month, p.pay_year
FROM payroll_records p JOIN employees e ON e.emp_id = p.emp_id
WHERE p.net = (SELECT MAX(net) FROM payroll_records);

-- Employees who have at least one pay slip
SELECT name FROM employees WHERE emp_id IN (SELECT DISTINCT emp_id FROM payroll_records);

-- ===== 5. View =====
CREATE OR REPLACE VIEW v_payslip_details AS
SELECT p.record_id, e.emp_id, e.name, e.department, e.designation,
       p.pay_month, p.pay_year, p.basic, p.hra, p.da, p.other_allowance,
       p.gross, p.pf, p.tax, p.total_deductions, p.net
FROM payroll_records p JOIN employees e ON e.emp_id = p.emp_id;

CREATE OR REPLACE VIEW v_department_summary AS
SELECT e.department, COUNT(DISTINCT e.emp_id) AS employees, ROUND(AVG(e.basic_salary),2) AS avg_basic
FROM employees e GROUP BY e.department;

SELECT * FROM v_payslip_details;
SELECT * FROM v_department_summary;

-- ===== 6. DCL (run as a privileged user such as root) =====
CREATE USER IF NOT EXISTS 'payroll_admin'@'localhost'  IDENTIFIED BY 'Admin@123';
CREATE USER IF NOT EXISTS 'payroll_viewer'@'localhost' IDENTIFIED BY 'View@123';
GRANT ALL PRIVILEGES ON payroll_db.* TO 'payroll_admin'@'localhost';
GRANT SELECT ON payroll_db.v_payslip_details   TO 'payroll_viewer'@'localhost';
GRANT SELECT ON payroll_db.v_department_summary TO 'payroll_viewer'@'localhost';
SHOW GRANTS FOR 'payroll_viewer'@'localhost';
-- REVOKE SELECT ON payroll_db.v_department_summary FROM 'payroll_viewer'@'localhost';

-- ===== 7. Data integrity tests (each of these should FAIL) =====
-- Negative salary (CHECK):
--   INSERT INTO employees VALUES (99, 'Bad', 'X', 'Y', -100);
-- Duplicate primary key:
--   INSERT INTO employees VALUES (1, 'Dup', 'X', 'Y', 100);
-- Pay slip for a non-existent employee (FOREIGN KEY):
--   INSERT INTO payroll_records (emp_id,pay_month,pay_year,basic,hra,da,other_allowance,gross,pf,tax,total_deductions,net)
--   VALUES (999,'May',2026,1,1,1,1,1,1,1,1,1);
-- Duplicate pay slip for same employee/month/year (UNIQUE):
--   run "Generate Pay Slip" twice in SQL with the same emp_id, month and year.
