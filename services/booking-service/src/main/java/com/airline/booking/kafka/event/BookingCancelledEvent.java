package com.airline.booking.kafka.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Event published when a booking is cancelled
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingCancelledEvent {

    private UUID bookingId;
    private String bookingReference;
    private String userId;
    private String flightId;
    private String reason;
    private String cancelledBy;
    private boolean refundRequested;
    private LocalDateTime timestamp;
}
