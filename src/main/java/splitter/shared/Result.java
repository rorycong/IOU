package splitter.shared;

import java.util.Objects;
import java.util.Optional;

/**
 * represents the outcome of an operation encapsulating a success indicator, an optional data payload, or a failure message
 *
 * @param <T> the type of data carried upon successful operation completion
 */
public final class Result<T> {
    private final boolean success;
    private final String failureReason;
    private final T data;

    private Result(boolean success, String failureReason, T data) {
        this.success = success;
        this.failureReason = failureReason;
        this.data = data;
    }

    /**
     * creates a successful result carrying the specified data payload
     *
     * @param <T> the payload type
     * @param data the successful operation data
     * @return a successful Result wrapping data
     */
    public static <T> Result<T> ok(T data) {
        return new Result<>(true, null, data);
    }

    /**
     * creates a successful result with no data payload
     *
     * @param <T> the payload type
     * @return a successful Result with null data
     */
    public static <T> Result<T> ok() {
        return new Result<>(true, null, null);
    }

    /**
     * creates a failed result with the specified error reason message
     *
     * @param <T> the expected payload type
     * @param reason the descriptive error message
     * @return a failed Result wrapping the failure reason
     * @throws NullPointerException if reason is null
     */
    public static <T> Result<T> fail(String reason) {
        Objects.requireNonNull(reason, "Failure reason cannot be null");
        return new Result<>(false, reason, null);
    }

    /**
     * returns whether the operation completed successfully
     *
     * @return true if successful, false otherwise
     */
    public boolean isSuccess() {
        return success;
    }

    /**
     * returns the explanation message if the operation failed
     *
     * @return the failure reason string, or null if successful
     */
    public String getFailureReason() {
        return failureReason;
    }

    /**
     * returns the data payload carried by a successful operation
     *
     * @return the data object, or null if failed or empty
     */
    public T getData() {
        return data;
    }

    /**
     * returns an optional wrapping the operation payload
     *
     * @return an Optional containing the data if non-null, or empty otherwise
     */
    public Optional<T> getOptionalData() {
        return Optional.ofNullable(data);
    }

    /**
     * returns a string representation describing the result state and payload
     *
     * @return a string representation of this result
     */
    @Override
    public String toString() {
        if (success) {
            return "Result.ok(" + data + ")";
        } else {
            return "Result.fail(" + failureReason + ")";
        }
    }
}
