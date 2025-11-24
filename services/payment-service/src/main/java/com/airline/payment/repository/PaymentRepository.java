package com.airline.payment.repository;

import com.airline.payment.entity.Payment;
import com.airline.payment.entity.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for Payment entity
 */
@Repository
public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    /**
     * Find payment by transaction ID (Stripe PaymentIntent ID)
     */
    Optional<Payment> findByTransactionId(String transactionId);

    /**
     * Find all payments for a booking
     */
    List<Payment> findByBookingIdOrderByCreatedAtDesc(String bookingId);

    /**
     * Find payment by booking ID and status
     */
    Optional<Payment> findByBookingIdAndPaymentStatus(String bookingId, PaymentStatus status);

    /**
     * Find authorized payments older than specified date (for expiry processing)
     */
    @Query("SELECT p FROM Payment p WHERE p.paymentStatus = 'AUTHORIZED' " +
           "AND p.authorizedAt < :expiryDate")
    List<Payment> findExpiredAuthorizations(@Param("expiryDate") LocalDateTime expiryDate);

    /**
     * Find payments by status and date range
     */
    @Query("SELECT p FROM Payment p WHERE p.paymentStatus = :status " +
           "AND p.createdAt BETWEEN :startDate AND :endDate")
    List<Payment> findByStatusAndDateRange(
        @Param("status") PaymentStatus status,
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate
    );

    /**
     * Find payments by customer email
     */
    List<Payment> findByCustomerEmailOrderByCreatedAtDesc(String customerEmail);

    /**
     * Check if payment exists for booking
     */
    boolean existsByBookingId(String bookingId);

    /**
     * Count payments by status
     */
    long countByPaymentStatus(PaymentStatus status);
}
