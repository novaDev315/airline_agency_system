package com.airline.booking.kafka;

import com.airline.booking.kafka.event.FlightAvailabilityUpdatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Kafka consumer for flight events
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class FlightEventConsumer {

    /**
     * Handle flight availability updated event
     */
    @KafkaListener(
        topics = "flight-events",
        groupId = "${spring.kafka.consumer.group-id}",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void handleFlightAvailabilityUpdated(FlightAvailabilityUpdatedEvent event) {
        log.info("Received FlightAvailabilityUpdatedEvent for flight: {}, available: {}",
            event.getFlightId(), event.isAvailable());

        // Update cached flight availability or notify relevant bookings
        // This is a placeholder for future implementation
        if (!event.isAvailable()) {
            log.warn("Flight {} is no longer available. Available seats: {}",
                event.getFlightId(), event.getAvailableSeats());
        }
    }
}
