package exceptions;

/**
 * Checked exception thrown when an item submission fails validation
 * (e.g., missing item name, invalid category, invalid date, or blank location).
 */
public class InvalidItemException extends Exception {

    public InvalidItemException(String message) {
        super(message);
    }

    public InvalidItemException(String message, Throwable cause) {
        super(message, cause);
    }
}
