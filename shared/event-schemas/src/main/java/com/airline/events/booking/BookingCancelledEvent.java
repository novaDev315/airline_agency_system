package com.airline.events.booking;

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
 * Event published when a booking is cancelled.
 * <p>
 * Triggers refund processing and cancellation notifications.
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BookingCancelledEvent extends BaseEvent {

    private static final String EVENT_TYPE = "BOOKING_CANCELLED";

    /**
     * Unique booking reference number.
     */
    private String bookingReference;

    /**
     * Booking ID.
     */
    private UUID bookingId;

    /**
     * Reason for cancellation.
     */
    private String cancellationReason;

    /**
     * Who initiated the cancellation.
     */
    private String cancelledBy;

    /**
     * Cancellation timestamp.
     */
    private LocalDateTime cancelledAt;

    /**
     * Whether refund is applicable.
     */
    private boolean refundApplicable;

    /**
     * Refund amount if applicable.
     */
    private BigDecimal refundAmount;

    /**
     * Currency code.
     */
    private String currency;

    /**
     * Cancellation penalty amount.
     */
    private BigDecimal penaltyAmount;

    /**
     * Original payment ID for refund processing.
     */
    private UUID paymentId;

    /**
     * Contact email for cancellation notification.
     */
    private String contactEmail;

    /**
     * Contact phone number.
     */
    private String contactPhone;

    @Override
    public String getEventType() {
        return EVENT_TYPE;
    }

    @Override
    public String getTopic() {
        return EventTopics.BOOKING_CANCELLED;
    }
}
