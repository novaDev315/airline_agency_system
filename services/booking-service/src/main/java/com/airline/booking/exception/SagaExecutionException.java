package com.airline.booking.exception;

/**
 * Exception thrown when a saga execution fails
 */
public class SagaExecutionException extends RuntimeException {

    private final String sagaId;
    private final String step;

    public SagaExecutionException(String message, String sagaId, String step) {
        super(message);
        this.sagaId = sagaId;
        this.step = step;
    }

    public SagaExecutionException(String message, String sagaId, String step, Throwable cause) {
        super(message, cause);
        this.sagaId = sagaId;
        this.step = step;
    }

    public String getSagaId() {
        return sagaId;
    }

    public String getStep() {
        return step;
    }
}
