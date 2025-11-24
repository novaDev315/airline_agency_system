package com.airline.booking.kafka.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Event published when a booking is created
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingCreatedEvent {

    private UUID bookingId;
    private String bookingReference;
    private String userId;
    private String flightId;
    private BigDecimal totalAmount;
    private String currency;
    private String contactEmail;
    private int passengerCount;
    private LocalDateTime timestamp;
}
