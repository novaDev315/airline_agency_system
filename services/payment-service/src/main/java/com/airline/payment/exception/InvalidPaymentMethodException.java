package com.airline.payment.exception;

/**
 * Exception thrown when an invalid payment method is provided
 */
public class InvalidPaymentMethodException extends RuntimeException {

    private final String paymentMethod;

    public InvalidPaymentMethodException(String message) {
        super(message);
        this.paymentMethod = null;
    }

    public InvalidPaymentMethodException(String message, String paymentMethod) {
        super(message);
        this.paymentMethod = paymentMethod;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }
}
