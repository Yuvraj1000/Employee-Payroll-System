package storage;

import model.Employee;
import model.PaySlip;

import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/** File-based {@link DataStore}: delegates to {@link CsvFileHandler}. */
public class CsvDataStore implements DataStore {

    private final String employeeCsvPath;
    private final String payrollCsvPath;

    public CsvDataStore(String employeeCsvPath, String payrollCsvPath) {
        this.employeeCsvPath = employeeCsvPath;
        this.payrollCsvPath = payrollCsvPath;
    }

    @Override
    public Map<Integer, Employee> loadEmployees() throws IOException {
        return CsvFileHandler.importEmployees(employeeCsvPath);
    }

    @Override
    public void saveEmployees(Collection<Employee> employees) throws IOException {
        CsvFileHandler.exportEmployees(employeeCsvPath, employees);
    }

    @Override
    public List<PaySlip> loadPayroll() throws IOException {
        return CsvFileHandler.importPayroll(payrollCsvPath);
    }

    @Override
    public void savePayroll(List<PaySlip> paySlips) throws IOException {
        CsvFileHandler.exportPayroll(payrollCsvPath, paySlips);
    }

    @Override
    public String describe() {
        return "CSV files (" + employeeCsvPath + ", " + payrollCsvPath + ")";
    }
}
