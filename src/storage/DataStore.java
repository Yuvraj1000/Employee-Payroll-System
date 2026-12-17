package storage;

import model.Employee;
import model.PaySlip;

import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Abstraction over where payroll data is persisted.
 * Implemented by {@link CsvDataStore} (files) and {@link JdbcDataStore} (MySQL via JDBC),
 * so the service classes do not care which one is used.
 */
public interface DataStore {

    /** Loads all employees, keyed by employee ID (insertion order preserved). */
    Map<Integer, Employee> loadEmployees() throws IOException;

    /** Persists the given employees so that the store matches this collection exactly. */
    void saveEmployees(Collection<Employee> employees) throws IOException;

    /** Loads all payroll records (pay slips). */
    List<PaySlip> loadPayroll() throws IOException;

    /** Persists the given pay slips so that the store matches this list exactly. */
    void savePayroll(List<PaySlip> paySlips) throws IOException;

    /** Human-readable description of the storage in use (for the start-up banner). */
    String describe();
}
