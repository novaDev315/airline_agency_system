package com.airline.notification.exception;

/**
 * Exception thrown when email sending fails.
 */
public class EmailSendFailedException extends RuntimeException {

    public EmailSendFailedException(String message) {
        super(message);
    }

    public EmailSendFailedException(String message, Throwable cause) {
        super(message, cause);
    }
}
