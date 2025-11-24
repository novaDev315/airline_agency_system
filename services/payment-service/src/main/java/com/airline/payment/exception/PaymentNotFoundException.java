package com.airline.payment.exception;

import java.util.UUID;

/**
 * Exception thrown when a payment is not found
 */
public class PaymentNotFoundException extends RuntimeException {

    private final UUID paymentId;

    public PaymentNotFoundException(String message) {
        super(message);
        this.paymentId = null;
    }

    public PaymentNotFoundException(String message, UUID paymentId) {
        super(message);
        this.paymentId = paymentId;
    }

    public UUID getPaymentId() {
        return paymentId;
    }
}
