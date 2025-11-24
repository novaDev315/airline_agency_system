package com.airline.booking.repository;

import com.airline.booking.entity.Booking;
import com.airline.booking.entity.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for Booking entity
 */
@Repository
public interface BookingRepository extends JpaRepository<Booking, UUID> {

    /**
     * Find booking by booking reference
     */
    Optional<Booking> findByBookingReference(String bookingReference);

    /**
     * Find booking by idempotency key
     */
    Optional<Booking> findByIdempotencyKey(String idempotencyKey);

    /**
     * Find all bookings for a user
     */
    List<Booking> findByUserIdOrderByCreatedAtDesc(String userId);

    /**
     * Find bookings by status
     */
    List<Booking> findByBookingStatus(BookingStatus status);

    /**
     * Find expired bookings that need to be cancelled
     */
    @Query("SELECT b FROM Booking b WHERE b.expiresAt < :now AND b.bookingStatus NOT IN :excludeStatuses")
    List<Booking> findExpiredBookings(
        @Param("now") LocalDateTime now,
        @Param("excludeStatuses") List<BookingStatus> excludeStatuses
    );

    /**
     * Count bookings by user and date range
     */
    @Query("SELECT COUNT(b) FROM Booking b WHERE b.userId = :userId AND b.createdAt BETWEEN :startDate AND :endDate")
    Long countByUserIdAndDateRange(
        @Param("userId") String userId,
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate
    );

    /**
     * Check if booking reference exists
     */
    boolean existsByBookingReference(String bookingReference);
}
