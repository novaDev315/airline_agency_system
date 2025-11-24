package com.airline.booking;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Booking Service Application
 *
 * Microservice responsible for managing flight bookings with Saga pattern
 * for distributed transaction coordination.
 *
 * Features:
 * - Booking creation and management
 * - Saga-based distributed transactions
 * - Kafka event-driven architecture
 * - State machine for booking lifecycle
 * - Optimistic locking for concurrency control
 */
@SpringBootApplication
@EnableScheduling
public class BookingServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(BookingServiceApplication.class, args);
    }
}
