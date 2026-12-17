package storage;

import model.Employee;
import model.PaySlip;
import model.SalaryStructure;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * MySQL-backed {@link DataStore} using plain JDBC (DriverManager, PreparedStatement,
 * transactions, try-with-resources).
 *
 * Configuration is read from db.properties (see db.properties.example) and can be
 * overridden with the environment variables DB_URL, DB_USER and DB_PASSWORD.
 *
 * Tables: employees(emp_id PK ...) and payroll_records(... emp_id FK -> employees ON DELETE CASCADE).
 */
public class JdbcDataStore implements DataStore {

    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/payroll_db?createDatabaseIfNotExist=true"
            + "&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String CONFIG_FILE = "db.properties";

    private final String url;
    private final String user;
    private final String password;

    public JdbcDataStore(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    /**
     * Builds a store from db.properties / environment variables, connects once,
     * and creates the tables if they do not exist yet.
     *
     * @throws StorageException if the driver is missing or the database is unreachable
     */
    public static JdbcDataStore connectFromConfig() throws StorageException {
        Properties props = new Properties();
        try (FileInputStream in = new FileInputStream(CONFIG_FILE)) {
            props.load(in);
        } catch (IOException e) {
            // No config file: fall back to defaults / environment variables
        }
        String url = firstNonBlank(System.getenv("DB_URL"), props.getProperty("db.url"), DEFAULT_URL);
        String user = firstNonBlank(System.getenv("DB_USER"), props.getProperty("db.user"), "root");
        String password = firstNonBlank(System.getenv("DB_PASSWORD"), props.getProperty("db.password"), "");

        JdbcDataStore store = new JdbcDataStore(url, user, password);
        store.initSchema();
        return store;
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.trim().isEmpty()) return v.trim();
        }
        return "";
    }

    private Connection open() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    // ==================== Schema ====================

    /** Creates the tables if they do not already exist (same definitions as sql/schema.sql). */
    public void initSchema() throws StorageException {
        String employees =
                "CREATE TABLE IF NOT EXISTS employees ("
                + " emp_id       INT           NOT NULL,"
                + " name         VARCHAR(100)  NOT NULL,"
                + " department   VARCHAR(50)   NOT NULL DEFAULT 'General',"
                + " designation  VARCHAR(50)   NOT NULL DEFAULT 'Staff',"
                + " basic_salary DECIMAL(12,2) NOT NULL,"
                + " PRIMARY KEY (emp_id),"
                + " CONSTRAINT chk_basic_salary CHECK (basic_salary >= 0)"
                + ")";
        String payroll =
                "CREATE TABLE IF NOT EXISTS payroll_records ("
                + " record_id        INT AUTO_INCREMENT NOT NULL,"
                + " emp_id           INT           NOT NULL,"
                + " pay_month        VARCHAR(15)   NOT NULL,"
                + " pay_year         INT           NOT NULL,"
                + " basic            DECIMAL(12,2) NOT NULL,"
                + " hra              DECIMAL(12,2) NOT NULL,"
                + " da               DECIMAL(12,2) NOT NULL,"
                + " other_allowance  DECIMAL(12,2) NOT NULL,"
                + " gross            DECIMAL(12,2) NOT NULL,"
                + " pf               DECIMAL(12,2) NOT NULL,"
                + " tax              DECIMAL(12,2) NOT NULL,"
                + " total_deductions DECIMAL(12,2) NOT NULL,"
                + " net              DECIMAL(12,2) NOT NULL,"
                + " PRIMARY KEY (record_id),"
                + " UNIQUE KEY uq_emp_month_year (emp_id, pay_month, pay_year),"
                + " CONSTRAINT fk_payroll_employee FOREIGN KEY (emp_id)"
                + "   REFERENCES employees (emp_id) ON DELETE CASCADE,"
                + " CONSTRAINT chk_net_nonneg CHECK (net >= 0)"
                + ")";
        try (Connection con = open(); Statement st = con.createStatement()) {
            st.execute(employees);
            st.execute(payroll);
        } catch (SQLException e) {
            throw new StorageException("Cannot connect to database at " + url + ": " + e.getMessage(), e);
        }
    }

    // ==================== Employees ====================

    @Override
    public Map<Integer, Employee> loadEmployees() throws IOException {
        String sql = "SELECT emp_id, name, department, designation, basic_salary FROM employees ORDER BY emp_id";
        Map<Integer, Employee> result = new LinkedHashMap<>();
        try (Connection con = open();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Employee e = new Employee(rs.getInt("emp_id"), rs.getString("name"),
                        rs.getString("department"), rs.getString("designation"),
                        rs.getDouble("basic_salary"));
                result.put(e.getEmpId(), e);
            }
        } catch (SQLException ex) {
            throw new StorageException("Failed to load employees: " + ex.getMessage(), ex);
        }
        return result;
    }

    @Override
    public void saveEmployees(Collection<Employee> employees) throws IOException {
        String upsert = "INSERT INTO employees (emp_id, name, department, designation, basic_salary) "
                + "VALUES (?, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE name = VALUES(name), department = VALUES(department), "
                + "designation = VALUES(designation), basic_salary = VALUES(basic_salary)";
        try (Connection con = open()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement ps = con.prepareStatement(upsert)) {
                    for (Employee e : employees) {
                        ps.setInt(1, e.getEmpId());
                        ps.setString(2, e.getName());
                        ps.setString(3, e.getDepartment());
                        ps.setString(4, e.getDesignation());
                        ps.setDouble(5, e.getBasicSalary());
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                deleteEmployeesNotIn(con, employees);
                con.commit();
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new StorageException("Failed to save employees: " + ex.getMessage(), ex);
        }
    }

    /** Removes rows for employees that no longer exist in memory (payroll rows cascade). */
    private void deleteEmployeesNotIn(Connection con, Collection<Employee> keep) throws SQLException {
        if (keep.isEmpty()) {
            try (Statement st = con.createStatement()) {
                st.executeUpdate("DELETE FROM employees");
            }
            return;
        }
        StringBuilder sql = new StringBuilder("DELETE FROM employees WHERE emp_id NOT IN (");
        for (int i = 0; i < keep.size(); i++) sql.append(i == 0 ? "?" : ",?");
        sql.append(")");
        try (PreparedStatement ps = con.prepareStatement(sql.toString())) {
            int i = 1;
            for (Employee e : keep) ps.setInt(i++, e.getEmpId());
            ps.executeUpdate();
        }
    }

    // ==================== Payroll ====================

    @Override
    public List<PaySlip> loadPayroll() throws IOException {
        // JOIN: name/department/designation live only in employees (3NF)
        String sql = "SELECT e.emp_id, e.name, e.department, e.designation, "
                + "p.pay_month, p.pay_year, p.basic "
                + "FROM payroll_records p JOIN employees e ON e.emp_id = p.emp_id "
                + "ORDER BY p.record_id";
        List<PaySlip> result = new ArrayList<>();
        try (Connection con = open();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Employee e = new Employee(rs.getInt("emp_id"), rs.getString("name"),
                        rs.getString("department"), rs.getString("designation"),
                        rs.getDouble("basic"));
                result.add(new PaySlip(e, rs.getString("pay_month"), rs.getInt("pay_year")));
            }
        } catch (SQLException ex) {
            throw new StorageException("Failed to load payroll records: " + ex.getMessage(), ex);
        }
        return result;
    }

    @Override
    public void savePayroll(List<PaySlip> paySlips) throws IOException {
        // Slips of employees that no longer exist are skipped (the FK would reject them anyway).
        String insert = "INSERT INTO payroll_records (emp_id, pay_month, pay_year, basic, hra, da, "
                + "other_allowance, gross, pf, tax, total_deductions, net) "
                + "SELECT ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ? FROM DUAL "
                + "WHERE EXISTS (SELECT 1 FROM employees WHERE emp_id = ?)";
        try (Connection con = open()) {
            con.setAutoCommit(false);
            try {
                try (Statement st = con.createStatement()) {
                    st.executeUpdate("DELETE FROM payroll_records");
                }
                try (PreparedStatement ps = con.prepareStatement(insert)) {
                    for (PaySlip slip : paySlips) {
                        SalaryStructure s = slip.getSalaryStructure();
                        ps.setInt(1, slip.getEmpId());
                        ps.setString(2, slip.getMonth());
                        ps.setInt(3, slip.getYear());
                        ps.setDouble(4, s.getBasicSalary());
                        ps.setDouble(5, s.getHra());
                        ps.setDouble(6, s.getDa());
                        ps.setDouble(7, s.getOtherAllowance());
                        ps.setDouble(8, s.getGrossSalary());
                        ps.setDouble(9, s.getPfDeduction());
                        ps.setDouble(10, s.getTaxDeduction());
                        ps.setDouble(11, s.getTotalDeductions());
                        ps.setDouble(12, s.getNetSalary());
                        ps.setInt(13, slip.getEmpId());
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                con.commit();
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new StorageException("Failed to save payroll records: " + ex.getMessage(), ex);
        }
    }

    @Override
    public String describe() {
        return "Database via JDBC (" + url.split("\\?")[0] + ")";
    }
}
