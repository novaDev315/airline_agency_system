package com.airline.booking.kafka.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Event consumed when flight availability is updated
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FlightAvailabilityUpdatedEvent {

    private String flightId;
    private int availableSeats;
    private boolean available;
    private LocalDateTime timestamp;
}
