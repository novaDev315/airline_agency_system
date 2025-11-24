package com.airline.booking.repository;

import com.airline.booking.entity.BookingPassenger;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Repository for BookingPassenger entity
 */
@Repository
public interface BookingPassengerRepository extends JpaRepository<BookingPassenger, UUID> {

    /**
     * Find all passengers for a booking
     */
    List<BookingPassenger> findByBookingId(UUID bookingId);

    /**
     * Delete all passengers for a booking
     */
    void deleteByBookingId(UUID bookingId);
}
