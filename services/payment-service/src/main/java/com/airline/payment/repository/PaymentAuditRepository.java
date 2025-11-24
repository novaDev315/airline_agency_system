package com.airline.payment.repository;

import com.airline.payment.entity.PaymentAudit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Repository for PaymentAudit entity
 */
@Repository
public interface PaymentAuditRepository extends JpaRepository<PaymentAudit, UUID> {

    /**
     * Find all audit logs for a payment
     */
    List<PaymentAudit> findByPaymentIdOrderByCreatedAtDesc(UUID paymentId);

    /**
     * Find audit logs by action
     */
    List<PaymentAudit> findByActionOrderByCreatedAtDesc(String action);

    /**
     * Find audit logs by date range
     */
    @Query("SELECT pa FROM PaymentAudit pa WHERE pa.createdAt BETWEEN :startDate AND :endDate " +
           "ORDER BY pa.createdAt DESC")
    List<PaymentAudit> findByDateRange(
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate
    );

    /**
     * Find failed operations for analysis
     */
    @Query("SELECT pa FROM PaymentAudit pa WHERE pa.errorMessage IS NOT NULL " +
           "ORDER BY pa.createdAt DESC")
    List<PaymentAudit> findFailedOperations();

    /**
     * Find audit logs by initiator
     */
    List<PaymentAudit> findByInitiatedByOrderByCreatedAtDesc(String initiatedBy);
}
