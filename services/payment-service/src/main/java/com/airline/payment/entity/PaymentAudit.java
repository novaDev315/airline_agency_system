package com.airline.payment.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Audit log for all payment operations
 * Provides immutable history of all payment actions for compliance and debugging
 */
@Entity
@Table(name = "payment_audits", indexes = {
    @Index(name = "idx_payment_audit_payment_id", columnList = "payment_id"),
    @Index(name = "idx_payment_audit_action", columnList = "action"),
    @Index(name = "idx_payment_audit_created_at", columnList = "created_at")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "payment_id", nullable = false)
    private UUID paymentId;

    @Column(name = "action", nullable = false, length = 50)
    private String action; // AUTHORIZE, CAPTURE, REFUND, CANCEL, FAIL

    @Column(name = "amount", precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "currency", length = 3)
    private String currency;

    @Column(name = "previous_status", length = 50)
    private String previousStatus;

    @Column(name = "new_status", length = 50)
    private String newStatus;

    @Column(name = "gateway_response", columnDefinition = "jsonb")
    private String gatewayResponse; // Full response from Stripe/payment gateway

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "initiated_by", length = 100)
    private String initiatedBy; // User ID or system

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "user_agent", columnDefinition = "TEXT")
    private String userAgent;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "metadata", columnDefinition = "jsonb")
    private String metadata; // Additional context
}
