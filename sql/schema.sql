-- Employee Payroll System | G12-JAVA-PID-23 | MySQL 8.x
-- Run once (the Java app also creates these tables automatically if they are missing):
--   mysql -u root -p < sql/schema.sql

CREATE DATABASE IF NOT EXISTS payroll_db;
USE payroll_db;

CREATE TABLE IF NOT EXISTS employees (
    emp_id       INT           NOT NULL,
    name         VARCHAR(100)  NOT NULL,
    department   VARCHAR(50)   NOT NULL DEFAULT 'General',
    designation  VARCHAR(50)   NOT NULL DEFAULT 'Staff',
    basic_salary DECIMAL(12,2) NOT NULL,
    PRIMARY KEY (emp_id),
    CONSTRAINT chk_basic_salary CHECK (basic_salary >= 0)
);

CREATE TABLE IF NOT EXISTS payroll_records (
    record_id        INT AUTO_INCREMENT NOT NULL,
    emp_id           INT           NOT NULL,
    pay_month        VARCHAR(15)   NOT NULL,
    pay_year         INT           NOT NULL,
    basic            DECIMAL(12,2) NOT NULL,
    hra              DECIMAL(12,2) NOT NULL,
    da               DECIMAL(12,2) NOT NULL,
    other_allowance  DECIMAL(12,2) NOT NULL,
    gross            DECIMAL(12,2) NOT NULL,
    pf               DECIMAL(12,2) NOT NULL,
    tax              DECIMAL(12,2) NOT NULL,
    total_deductions DECIMAL(12,2) NOT NULL,
    net              DECIMAL(12,2) NOT NULL,
    PRIMARY KEY (record_id),
    UNIQUE KEY uq_emp_month_year (emp_id, pay_month, pay_year),
    CONSTRAINT fk_payroll_employee FOREIGN KEY (emp_id)
        REFERENCES employees (emp_id) ON DELETE CASCADE,
    CONSTRAINT chk_net_nonneg CHECK (net >= 0)
);

CREATE INDEX idx_employees_department ON employees (department);
