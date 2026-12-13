package exceptions;

/**
 * Checked exception thrown when a user tries to register an identical
 * lost/found report or duplicate university account.
 */
public class DuplicateReportException extends Exception {

    public DuplicateReportException(String message) {
        super(message);
    }
}
