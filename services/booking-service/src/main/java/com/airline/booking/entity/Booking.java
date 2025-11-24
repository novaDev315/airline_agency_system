package com.airline.booking.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Booking entity representing a flight reservation
 * Uses optimistic locking to prevent double-booking
 */
@Entity
@Table(name = "bookings", indexes = {
    @Index(name = "idx_booking_reference", columnList = "booking_reference", unique = true),
    @Index(name = "idx_user_id", columnList = "user_id"),
    @Index(name = "idx_booking_status", columnList = "booking_status"),
    @Index(name = "idx_expires_at", columnList = "expires_at"),
    @Index(name = "idx_idempotency_key", columnList = "idempotency_key", unique = true)
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * Unique 6-character booking reference (e.g., ABC123)
     */
    @Column(name = "booking_reference", nullable = false, unique = true, length = 6)
    private String bookingReference;

    /**
     * User who created the booking
     */
    @Column(name = "user_id", nullable = false)
    private String userId;

    /**
     * Flight offer identifier from flight-search-service
     */
    @Column(name = "flight_id", nullable = false)
    private String flightId;

    /**
     * Current status of the booking
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "booking_status", nullable = false)
    private BookingStatus bookingStatus;

    /**
     * Total booking amount
     */
    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    /**
     * Currency code (ISO 4217)
     */
    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    /**
     * Contact email for notifications
     */
    @Column(name = "contact_email", nullable = false)
    private String contactEmail;

    /**
     * Contact phone number
     */
    @Column(name = "contact_phone", nullable = false)
    private String contactPhone;

    /**
     * GDS PNR (Passenger Name Record) - set after confirmation
     */
    @Column(name = "gds_pnr", length = 10)
    private String gdsPnr;

    /**
     * Stripe payment method ID
     */
    @Column(name = "payment_method_id")
    private String paymentMethodId;

    /**
     * Stripe payment intent ID
     */
    @Column(name = "payment_intent_id")
    private String paymentIntentId;

    /**
     * Idempotency key to prevent duplicate bookings
     */
    @Column(name = "idempotency_key", unique = true)
    private String idempotencyKey;

    /**
     * Booking expiry timestamp (default 15 minutes)
     */
    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    /**
     * Version for optimistic locking
     */
    @Version
    @Column(name = "version")
    private Long version;

    /**
     * Passengers associated with this booking
     */
    @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<BookingPassenger> passengers = new ArrayList<>();

    /**
     * State history for audit trail
     */
    @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<BookingStateHistory> stateHistory = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /**
     * Helper method to add passenger to booking
     */
    public void addPassenger(BookingPassenger passenger) {
        passengers.add(passenger);
        passenger.setBooking(this);
    }

    /**
     * Helper method to add state history entry
     */
    public void addStateHistory(BookingStateHistory history) {
        stateHistory.add(history);
        history.setBooking(this);
    }

    /**
     * Check if booking is expired
     */
    public boolean isExpired() {
        return expiresAt != null && LocalDateTime.now().isAfter(expiresAt);
    }

    /**
     * Check if booking can be cancelled
     */
    public boolean isCancellable() {
        return bookingStatus == BookingStatus.CONFIRMED
            || bookingStatus == BookingStatus.PAYMENT_AUTHORIZED
            || bookingStatus == BookingStatus.PAYMENT_PENDING;
    }
}
