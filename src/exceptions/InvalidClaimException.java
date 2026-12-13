package exceptions;

/**
 * Checked exception thrown when an ownership claim is invalid, empty,
 * or attempts an illegal state transition.
 */
public class InvalidClaimException extends Exception {

    public InvalidClaimException(String message) {
        super(message);
    }
}
