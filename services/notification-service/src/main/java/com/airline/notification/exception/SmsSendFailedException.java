package com.airline.notification.exception;

/**
 * Exception thrown when SMS sending fails.
 */
public class SmsSendFailedException extends RuntimeException {

    public SmsSendFailedException(String message) {
        super(message);
    }

    public SmsSendFailedException(String message, Throwable cause) {
        super(message, cause);
    }
}
