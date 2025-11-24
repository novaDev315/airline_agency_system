package com.airline.booking.repository;

import com.airline.booking.entity.BookingStateHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Repository for BookingStateHistory entity
 */
@Repository
public interface BookingStateHistoryRepository extends JpaRepository<BookingStateHistory, UUID> {

    /**
     * Find all state history for a booking, ordered by creation time
     */
    List<BookingStateHistory> findByBookingIdOrderByCreatedAtAsc(UUID bookingId);

    /**
     * Find latest state history entry for a booking
     */
    BookingStateHistory findFirstByBookingIdOrderByCreatedAtDesc(UUID bookingId);
}
