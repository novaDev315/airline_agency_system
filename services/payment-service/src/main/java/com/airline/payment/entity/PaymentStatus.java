package com.airline.payment.entity;

/**
 * Payment status enum representing the lifecycle of a payment transaction
 */
public enum PaymentStatus {
    /**
     * Payment initiated but not yet authorized
     */
    PENDING,

    /**
     * Funds authorized (held) but not yet captured
     */
    AUTHORIZED,

    /**
     * Funds captured and transferred
     */
    CAPTURED,

    /**
     * Payment failed or declined
     */
    FAILED,

    /**
     * Authorization cancelled before capture
     */
    CANCELLED,

    /**
     * Payment refunded (full or partial)
     */
    REFUNDED,

    /**
     * Refund is being processed
     */
    REFUND_PENDING
}
