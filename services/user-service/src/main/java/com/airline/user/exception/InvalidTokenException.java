package com.airline.user.exception;

/**
 * Exception thrown when a token (JWT, refresh, verification) is invalid or expired.
 */
public class InvalidTokenException extends RuntimeException {

    private static final String DEFAULT_MESSAGE = "Invalid or expired token";

    public InvalidTokenException() {
        super(DEFAULT_MESSAGE);
    }

    public InvalidTokenException(String message) {
        super(message);
    }

    public InvalidTokenException(String message, Throwable cause) {
        super(message, cause);
    }
}
