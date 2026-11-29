package splitter.server.model;

/**
 * represents an exception thrown when database or file storage read and write operations fail
 */
public class StorageException extends RuntimeException {
    /**
     * constructs a storage exception with the specified detail message
     *
     * @param message the detail error message
     */
    public StorageException(String message) {
        super(message);
    }

    /**
     * constructs a storage exception with the specified detail message and underlying cause
     *
     * @param message the detail error message
     * @param cause the underlying cause
     */
    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
