package com.airline.user.exception;

/**
 * Exception thrown when attempting to access a locked account.
 */
public class AccountLockedException extends RuntimeException {

    private static final String DEFAULT_MESSAGE = "Account is locked due to multiple failed login attempts";

    public AccountLockedException() {
        super(DEFAULT_MESSAGE);
    }

    public AccountLockedException(String message) {
        super(message);
    }

    public AccountLockedException(String message, Throwable cause) {
        super(message, cause);
    }
}
