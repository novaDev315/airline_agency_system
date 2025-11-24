package com.airline.booking.exception;

/**
 * Exception thrown when an operation is attempted on a booking in an invalid state
 */
public class InvalidBookingStateException extends RuntimeException {

    public InvalidBookingStateException(String message) {
        super(message);
    }

    public InvalidBookingStateException(String message, Throwable cause) {
        super(message, cause);
    }
}
