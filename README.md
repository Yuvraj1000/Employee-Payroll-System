# Employee Payroll System

**Project ID:** G12-JAVA-PID-23 | **Group:** G12  
**Submitted by:** Yuvraj Singh, Hardik Chhabra, Ishant Goyal  
**Submitted to:** Mr. Rahul  
**Department of Computer Science and Engineering, Chitkara University, Punjab**

---

## Project Description

The **Employee Payroll System** is a Java-based application that manages employee records, calculates salaries with allowances and deductions, generates pay slips, and maintains monthly payroll records. It features a Core Java console-based backend with **MySQL database storage through JDBC** (CSV files are kept as an automatic fallback) and an HTML/CSS web interface for visual reference.

## Features

1. **Employee Management** — Add, view, update, delete, and search employee records
2. **Salary Structure** — Basic salary with HRA (20%), DA (15%), and Other Allowance (10%)
3. **Salary Calculation** — Compute gross salary, apply deductions (PF 12%, Tax 5%), calculate net salary
4. **Pay Slip Generation** — Generate formatted salary slips for employees
5. **Monthly Payroll Records** — Maintain and view monthly payroll summaries
6. **Data Persistence** — Employee and payroll data stored in a MySQL database via JDBC (PreparedStatement, transactions); falls back to CSV files if the database is unavailable

## Technology Stack

| Component      | Technology                              |
|----------------|-----------------------------------------|
| **Backend**    | Core Java                               |
| **Frontend**   | HTML + CSS (forms, tables, salary slips)|
| **Data Storage** | MySQL via JDBC (CSV fallback)         |
| **Collections** | ArrayList, HashMap, LinkedHashMap      |

## Project Structure

```
employee payroll/
├── src/
│   ├── model/
│   │   ├── Employee.java          # Employee record (Comparable, equals/hashCode)
│   │   ├── SalaryStructure.java   # Salary breakdown (allowances & deductions)
│   │   └── PaySlip.java           # Monthly pay slip (composition)
│   ├── service/
│   │   ├── EmployeeService.java   # CRUD operations (HashMap, Stream API)
│   │   ├── SalaryCalculator.java  # Salary computation (static methods, Streams)
│   │   └── PayrollService.java    # Payroll generation & records (ArrayList, Streams)
│   ├── storage/
│   │   ├── DataStore.java         # Storage interface (database or CSV)
│   │   ├── JdbcDataStore.java     # MySQL storage using JDBC
│   │   ├── CsvDataStore.java      # CSV storage (fallback)
│   │   ├── StorageException.java
│   │   └── CsvFileHandler.java    # CSV File I/O (try-with-resources, BufferedReader/Writer)
│   └── EmployeePayrollApp.java    # Main application (console menu)
├── data/
│   ├── employees.csv              # Employee data storage
│   └── payroll.csv                # Payroll records storage
├── web/
│   ├── index.html                 # Web interface (all pages)
│   └── style.css                  # Styling
└── README.md                      # This file
```

## How to Compile and Run

### Prerequisites
- Java JDK 11 or higher
- MySQL Server 8.x (optional: without it the app uses the CSV files)
- MySQL Connector/J jar (the JDBC driver)

### 1. Set up the database
1. Start MySQL and create the tables: `mysql -u root -p < sql/schema.sql`
   (optional, the app also creates them automatically on first run).
2. Download **MySQL Connector/J** (choose "Platform Independent", ZIP) from https://dev.mysql.com/downloads/connector/j/ and copy the `mysql-connector-j-*.jar` file into the `lib/` folder.
3. Copy `db.properties.example` to `db.properties` and enter your MySQL user and password.
   (`db.properties` is git-ignored, so your password is never uploaded.)

### 2. Compile
```bash
javac -cp "lib/*" -d out src/model/*.java src/storage/*.java src/service/*.java src/EmployeePayrollApp.java
```

### 3. Run
```bash
# Windows
java -cp "out;lib/*" EmployeePayrollApp

# macOS / Linux
java -cp "out:lib/*" EmployeePayrollApp
```
The start-up message shows `Storage in use: Database via JDBC (...)`. On the first run with an empty database, the existing CSV data is imported automatically. If MySQL cannot be reached, the app prints the reason and continues with the CSV files.

### Database design
| Table | Purpose |
|-------|---------|
| `employees` | emp_id (PK), name, department, designation, basic_salary (CHECK >= 0) |
| `payroll_records` | one pay slip per employee per month; emp_id is a FOREIGN KEY to `employees` (ON DELETE CASCADE); UNIQUE (emp_id, pay_month, pay_year) |

`sql/queries.sql` contains the joins, subqueries, views, DCL (GRANT/REVOKE) and integrity-test queries.

### Viewing the Web Interface
Open `web/index.html` in any web browser.

## Java Concepts Demonstrated

| Concept                    | Where Used                                            |
|----------------------------|-------------------------------------------------------|
| **OOP (Encapsulation)**    | Employee, SalaryStructure, PaySlip classes             |
| **Comparable interface**   | Employee.compareTo() for natural ordering by ID        |
| **Comparator**             | EmployeeService — sort by salary descending            |
| **equals() / hashCode()**  | Employee — contract for HashMap/HashSet usage          |
| **Collections (ArrayList)**| PayrollService — ordered payroll records               |
| **Collections (HashMap)**  | EmployeeService — O(1) lookup by employee ID           |
| **Collections (LinkedHashMap)** | CsvFileHandler — insertion-order preserved import |
| **Stream API & Lambdas**   | Search, filter, aggregate operations across services   |
| **Exception Handling**     | try-catch, IllegalArgumentException, input validation  |
| **Try-with-resources**     | CsvFileHandler — auto-close BufferedReader/Writer      |
| **File I/O (Buffered)**    | CsvFileHandler — BufferedReader, BufferedWriter        |
| **StringBuilder**          | PaySlip.generateSlip(), Employee.toString()            |
| **Wrapper Classes**        | Integer.parseInt, Double.parseDouble in CSV parsing    |
| **String Methods**         | trim(), split(), toLowerCase(), isEmpty(), contains()  |
| **Input Validation**       | Scanner bug fix, range checks, null checks             |

## Salary Calculation Formula

```
Allowances:
  HRA             = Basic × 20%
  DA              = Basic × 15%
  Other Allowance = Basic × 10%

Gross Salary = Basic + HRA + DA + Other Allowance

Deductions:
  PF  = Basic × 12%
  Tax = Gross × 5%

Net Salary = Gross Salary - (PF + Tax)
```

## Sample Output

```
╔═══════════════════════════════════════════════════╗
║         EMPLOYEE PAYROLL SYSTEM                   ║
║         Project ID: G12-JAVA-PID-23              ║
║         Chitkara University, Punjab               ║
╚═══════════════════════════════════════════════════╝

--- All Employees (5) ---
ID      Name                  Department       Designation      Basic Salary
----------------------------------------------------------------------------
1       Yuvraj Singh          Engineering      Software Dev       50,000.00
2       Hardik Chhabra        Engineering      Backend Dev        48,000.00
3       Ishant Goyal          Finance          Accounts Mgr       55,000.00
4       Priya Sharma          HR               HR Executive       42,000.00
5       Rahul Kumar           Marketing        Marketing Analyst  55,000.00
```

---

*Employee Payroll System © 2026 | Chitkara University, Punjab*
