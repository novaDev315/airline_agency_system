package com.airline.events.payment;

import com.airline.events.BaseEvent;
import com.airline.events.EventTopics;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Event published when a payment is captured (funds transferred).
 * <p>
 * Triggers booking confirmation workflow.
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PaymentCapturedEvent extends BaseEvent {

    private static final String EVENT_TYPE = "PAYMENT_CAPTURED";

    /**
     * Payment ID.
     */
    private UUID paymentId;

    /**
     * Associated booking ID.
     */
    private UUID bookingId;

    /**
     * Booking reference number.
     */
    private String bookingReference;

    /**
     * Captured amount.
     */
    private BigDecimal amount;

    /**
     * Currency code.
     */
    private String currency;

    /**
     * Payment provider (e.g., STRIPE, PAYPAL).
     */
    private String paymentProvider;

    /**
     * Provider's transaction ID.
     */
    private String providerTransactionId;

    /**
     * Payment method type.
     */
    private String paymentMethod;

    /**
     * Capture timestamp.
     */
    private LocalDateTime capturedAt;

    /**
     * Fee charged by payment provider.
     */
    private BigDecimal providerFee;

    /**
     * Net amount after fees.
     */
    private BigDecimal netAmount;

    /**
     * Receipt URL from provider.
     */
    private String receiptUrl;

    @Override
    public String getEventType() {
        return EVENT_TYPE;
    }

    @Override
    public String getTopic() {
        return EventTopics.PAYMENT_CAPTURED;
    }
}
