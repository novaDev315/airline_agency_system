package com.airline.payment.exception;

/**
 * Exception thrown when a refund operation fails
 */
public class RefundFailedException extends RuntimeException {

    private final String paymentId;
    private final String refundId;

    public RefundFailedException(String message) {
        super(message);
        this.paymentId = null;
        this.refundId = null;
    }

    public RefundFailedException(String message, Throwable cause) {
        super(message, cause);
        this.paymentId = null;
        this.refundId = null;
    }

    public RefundFailedException(String message, String paymentId, String refundId) {
        super(message);
        this.paymentId = paymentId;
        this.refundId = refundId;
    }

    public RefundFailedException(String message, String paymentId, String refundId, Throwable cause) {
        super(message, cause);
        this.paymentId = paymentId;
        this.refundId = refundId;
    }

    public String getPaymentId() {
        return paymentId;
    }

    public String getRefundId() {
        return refundId;
    }
}
