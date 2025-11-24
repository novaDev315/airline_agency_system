package com.airline.user.exception;

/**
 * Exception thrown when attempting to login with an unverified email.
 */
public class EmailNotVerifiedException extends RuntimeException {

    private static final String DEFAULT_MESSAGE = "Email address has not been verified";

    public EmailNotVerifiedException() {
        super(DEFAULT_MESSAGE);
    }

    public EmailNotVerifiedException(String message) {
        super(message);
    }

    public EmailNotVerifiedException(String message, Throwable cause) {
        super(message, cause);
    }
}
