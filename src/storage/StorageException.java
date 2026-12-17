package storage;

import java.io.IOException;

/**
 * Signals a failure while reading from or writing to the data store
 * (CSV file or database). Extends IOException so existing handlers keep working.
 */
public class StorageException extends IOException {
    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
