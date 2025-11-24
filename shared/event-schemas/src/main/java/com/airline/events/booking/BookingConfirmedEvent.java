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
import java.util.List;
import java.util.UUID;

/**
 * Event published when a booking is confirmed after successful payment.
 * <p>
 * Triggers ticketing process and confirmation notifications.
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BookingConfirmedEvent extends BaseEvent {

    private static final String EVENT_TYPE = "BOOKING_CONFIRMED";

    /**
     * Unique booking reference number.
     */
    private String bookingReference;

    /**
     * Booking ID.
     */
    private UUID bookingId;

    /**
     * Payment ID that confirmed the booking.
     */
    private UUID paymentId;

    /**
     * Payment transaction reference.
     */
    private String paymentReference;

    /**
     * Total amount paid.
     */
    private BigDecimal amountPaid;

    /**
     * Currency code.
     */
    private String currency;

    /**
     * Confirmation timestamp.
     */
    private LocalDateTime confirmedAt;

    /**
     * PNR (Passenger Name Record) from airline.
     */
    private String pnr;

    /**
     * List of ticket numbers issued.
     */
    private List<String> ticketNumbers;

    /**
     * Contact email for sending confirmation.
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
        return EventTopics.BOOKING_CONFIRMED;
    }
}
