package com.airline.booking.config;

import com.airline.booking.service.BookingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduled tasks for booking service
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class BookingScheduler {

    private final BookingService bookingService;

    /**
     * Clean up expired bookings every 5 minutes
     */
    @Scheduled(fixedRate = 300000) // 5 minutes in milliseconds
    public void cleanupExpiredBookings() {
        log.info("Starting scheduled cleanup of expired bookings");
        try {
            bookingService.cleanupExpiredBookings();
        } catch (Exception e) {
            log.error("Error during scheduled cleanup of expired bookings", e);
        }
    }
}
