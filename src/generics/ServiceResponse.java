package generics;

/**
 * Reusable generic wrapper for service-layer results (Lectures 47-48: Generics & Diamond Operator).
 */
public class ServiceResponse<T> {

    private final boolean success;
    private final String message;
    private final T data;

    public ServiceResponse(boolean success, String message, T data) {
        this.success = success;
        this.message = message;
        this.data = data;
    }

    public static <T> ServiceResponse<T> ok(String message, T data) {
        return new ServiceResponse<>(true, message, data);
    }

    public static <T> ServiceResponse<T> fail(String message) {
        return new ServiceResponse<>(false, message, null);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public T getData() {
        return data;
    }

    @Override
    public String toString() {
        return (success ? "[OK] " : "[FAIL] ") + message;
    }
}
