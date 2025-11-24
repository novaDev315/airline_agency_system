package com.airline.payment.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Payment entity representing a payment transaction
 *
 * PCI Compliance Notes:
 * - Never stores raw card numbers or CVV
 * - Card data tokenized via Stripe
 * - Only stores last 4 digits and brand for display
 */
@Entity
@Table(name = "payments", indexes = {
    @Index(name = "idx_booking_id", columnList = "booking_id"),
    @Index(name = "idx_transaction_id", columnList = "transaction_id"),
    @Index(name = "idx_payment_status", columnList = "payment_status"),
    @Index(name = "idx_created_at", columnList = "created_at")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "booking_id", nullable = false)
    private String bookingId;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false)
    private PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_provider", nullable = false)
    private PaymentProvider paymentProvider;

    @Column(name = "transaction_id", unique = true, nullable = false)
    private String transactionId; // Stripe PaymentIntent ID

    @Column(name = "amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false)
    private PaymentStatus paymentStatus;

    @Column(name = "card_last_four", length = 4)
    private String cardLastFour; // PCI compliant - only last 4 digits

    @Column(name = "card_brand", length = 50)
    private String cardBrand; // visa, mastercard, amex, etc.

    @Column(name = "authorization_code", length = 100)
    private String authorizationCode;

    @Column(name = "customer_email", nullable = false)
    private String customerEmail;

    @Column(name = "customer_name")
    private String customerName;

    @Column(name = "refunded_amount", precision = 19, scale = 2)
    private BigDecimal refundedAmount;

    @Column(name = "authorized_at")
    private LocalDateTime authorizedAt;

    @Column(name = "captured_at")
    private LocalDateTime capturedAt;

    @Column(name = "failed_at")
    private LocalDateTime failedAt;

    @Column(name = "refunded_at")
    private LocalDateTime refundedAt;

    @Column(name = "failure_reason", columnDefinition = "TEXT")
    private String failureReason;

    @Column(name = "metadata", columnDefinition = "jsonb")
    private String metadata; // Additional booking/flight info as JSON

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Version
    private Long version; // Optimistic locking

    /**
     * Check if payment can be captured
     */
    public boolean canCapture() {
        return paymentStatus == PaymentStatus.AUTHORIZED;
    }

    /**
     * Check if payment can be refunded
     */
    public boolean canRefund() {
        return paymentStatus == PaymentStatus.CAPTURED &&
               (refundedAmount == null || refundedAmount.compareTo(amount) < 0);
    }

    /**
     * Check if payment can be cancelled
     */
    public boolean canCancel() {
        return paymentStatus == PaymentStatus.AUTHORIZED;
    }

    /**
     * Get remaining refundable amount
     */
    public BigDecimal getRemainingRefundableAmount() {
        if (refundedAmount == null) {
            return amount;
        }
        return amount.subtract(refundedAmount);
    }
}
