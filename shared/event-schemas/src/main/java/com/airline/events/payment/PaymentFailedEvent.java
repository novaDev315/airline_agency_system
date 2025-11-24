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
 * Event published when a payment fails.
 * <p>
 * Triggers booking cancellation and failure notification workflows.
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PaymentFailedEvent extends BaseEvent {

    private static final String EVENT_TYPE = "PAYMENT_FAILED";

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
     * Attempted amount.
     */
    private BigDecimal amount;

    /**
     * Currency code.
     */
    private String currency;

    /**
     * Payment provider.
     */
    private String paymentProvider;

    /**
     * Payment method type.
     */
    private String paymentMethod;

    /**
     * Error code from provider.
     */
    private String errorCode;

    /**
     * Human-readable error message.
     */
    private String errorMessage;

    /**
     * Decline reason (if applicable).
     */
    private String declineReason;

    /**
     * Failure type (e.g., DECLINED, INSUFFICIENT_FUNDS, EXPIRED_CARD).
     */
    private String failureType;

    /**
     * Failure timestamp.
     */
    private LocalDateTime failedAt;

    /**
     * Whether retry is possible.
     */
    private boolean retryable;

    /**
     * Number of retry attempts so far.
     */
    private int retryCount;

    /**
     * Contact email for notification.
     */
    private String contactEmail;

    @Override
    public String getEventType() {
        return EVENT_TYPE;
    }

    @Override
    public String getTopic() {
        return EventTopics.PAYMENT_FAILED;
    }
}
