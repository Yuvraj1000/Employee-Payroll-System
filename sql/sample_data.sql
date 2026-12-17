USE payroll_db;

INSERT IGNORE INTO employees (emp_id, name, department, designation, basic_salary) VALUES
 (1, 'Yuvraj Singh',   'Engineering', 'Software Developer', 50000.00),
 (2, 'Hardik Chhabra', 'Engineering', 'Backend Developer',  48000.00),
 (3, 'Ishant Goyal',   'Finance',     'Accounts Manager',   55000.00),
 (4, 'Priya Sharma',   'HR',          'HR Executive',       42000.00),
 (5, 'Rahul Kumar',    'Marketing',   'Marketing Analyst',  55000.00);
-- Payroll rows are created by the Java application (Generate Pay Slip / Monthly Payroll).
