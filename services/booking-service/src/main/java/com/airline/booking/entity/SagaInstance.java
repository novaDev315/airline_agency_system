package com.airline.booking.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Saga instance for tracking distributed transaction state
 * Enables saga recovery and compensation
 */
@Entity
@Table(name = "saga_instances", indexes = {
    @Index(name = "idx_saga_correlation_id", columnList = "correlation_id"),
    @Index(name = "idx_saga_state", columnList = "saga_state"),
    @Index(name = "idx_saga_type", columnList = "saga_type")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SagaInstance {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * Type of saga (e.g., BOOKING_SAGA)
     */
    @Column(name = "saga_type", nullable = false)
    private String sagaType;

    /**
     * Correlation ID (typically booking ID)
     */
    @Column(name = "correlation_id", nullable = false)
    private String correlationId;

    /**
     * Current saga state
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "saga_state", nullable = false)
    private SagaState sagaState;

    /**
     * Current step being executed
     */
    @Column(name = "current_step", nullable = false)
    private String currentStep;

    /**
     * Saga payload as JSON
     */
    @Column(name = "payload", columnDefinition = "TEXT")
    private String payload;

    /**
     * Compensation data as JSON
     */
    @Column(name = "compensation_data", columnDefinition = "TEXT")
    private String compensationData;

    /**
     * Error message if saga failed
     */
    @Column(name = "error_message", length = 1000)
    private String errorMessage;

    /**
     * Number of retry attempts
     */
    @Column(name = "retry_count")
    @Builder.Default
    private Integer retryCount = 0;

    /**
     * Maximum retry attempts before marking as failed
     */
    @Column(name = "max_retries")
    @Builder.Default
    private Integer maxRetries = 3;

    /**
     * Version for optimistic locking
     */
    @Version
    @Column(name = "version")
    private Long version;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    /**
     * Check if saga can be retried
     */
    public boolean canRetry() {
        return retryCount < maxRetries;
    }

    /**
     * Increment retry count
     */
    public void incrementRetry() {
        this.retryCount++;
    }
}
