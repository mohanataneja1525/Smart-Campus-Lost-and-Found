package exceptions;

/**
 * Checked exception wrapping file-based persistence or data-loading errors
 * so console menus and services can handle failures gracefully.
 */
public class StorageException extends Exception {

    public StorageException(String message) {
        super(message);
    }

    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
