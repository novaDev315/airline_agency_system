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
 * Event published when a new booking is created.
 * <p>
 * Triggers payment processing and notification workflows.
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BookingCreatedEvent extends BaseEvent {

    private static final String EVENT_TYPE = "BOOKING_CREATED";

    /**
     * Unique booking reference number.
     */
    private String bookingReference;

    /**
     * Booking ID.
     */
    private UUID bookingId;

    /**
     * Status of the booking.
     */
    private String status;

    /**
     * Flight segments included in the booking.
     */
    private List<FlightSegment> flightSegments;

    /**
     * Passengers included in the booking.
     */
    private List<PassengerInfo> passengers;

    /**
     * Total price of the booking.
     */
    private BigDecimal totalPrice;

    /**
     * Currency code (e.g., USD, EUR).
     */
    private String currency;

    /**
     * Contact email for the booking.
     */
    private String contactEmail;

    /**
     * Contact phone for the booking.
     */
    private String contactPhone;

    /**
     * Expiration time for payment.
     */
    private LocalDateTime paymentDeadline;

    @Override
    public String getEventType() {
        return EVENT_TYPE;
    }

    @Override
    public String getTopic() {
        return EventTopics.BOOKING_CREATED;
    }

    /**
     * Flight segment details.
     */
    @Data
    @SuperBuilder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class FlightSegment {
        private String flightNumber;
        private String airline;
        private String departureAirport;
        private String arrivalAirport;
        private LocalDateTime departureTime;
        private LocalDateTime arrivalTime;
        private String cabinClass;
    }

    /**
     * Passenger information.
     */
    @Data
    @SuperBuilder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class PassengerInfo {
        private String firstName;
        private String lastName;
        private String dateOfBirth;
        private String passengerType;
        private String documentType;
        private String documentNumber;
    }
}
