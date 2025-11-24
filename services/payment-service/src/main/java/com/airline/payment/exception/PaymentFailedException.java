package com.airline.payment.exception;

/**
 * Exception thrown when a payment operation fails
 */
public class PaymentFailedException extends RuntimeException {

    private final String paymentId;
    private final String errorCode;

    public PaymentFailedException(String message) {
        super(message);
        this.paymentId = null;
        this.errorCode = null;
    }

    public PaymentFailedException(String message, Throwable cause) {
        super(message, cause);
        this.paymentId = null;
        this.errorCode = null;
    }

    public PaymentFailedException(String message, String paymentId, String errorCode) {
        super(message);
        this.paymentId = paymentId;
        this.errorCode = errorCode;
    }

    public PaymentFailedException(String message, String paymentId, String errorCode, Throwable cause) {
        super(message, cause);
        this.paymentId = paymentId;
        this.errorCode = errorCode;
    }

    public String getPaymentId() {
        return paymentId;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
