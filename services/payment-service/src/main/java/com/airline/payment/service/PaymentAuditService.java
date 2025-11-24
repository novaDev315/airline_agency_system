package com.airline.payment.service;

import com.airline.payment.entity.Payment;
import com.airline.payment.entity.PaymentAudit;
import com.airline.payment.repository.PaymentAuditRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Service for auditing all payment operations
 * Maintains immutable audit trail for compliance and debugging
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentAuditService {

    private final PaymentAuditRepository auditRepository;
    private final ObjectMapper objectMapper;

    /**
     * Log payment authorization
     * Uses REQUIRES_NEW to ensure audit is saved even if main transaction rolls back
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logAuthorization(
        Payment payment,
        Object gatewayResponse,
        String initiatedBy,
        String ipAddress
    ) {
        createAuditLog(
            payment.getId(),
            "AUTHORIZE",
            payment.getAmount(),
            payment.getCurrency(),
            null,
            payment.getPaymentStatus().name(),
            gatewayResponse,
            null,
            initiatedBy,
            ipAddress
        );
    }

    /**
     * Log payment capture
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logCapture(
        Payment payment,
        String previousStatus,
        Object gatewayResponse,
        String initiatedBy
    ) {
        createAuditLog(
            payment.getId(),
            "CAPTURE",
            payment.getAmount(),
            payment.getCurrency(),
            previousStatus,
            payment.getPaymentStatus().name(),
            gatewayResponse,
            null,
            initiatedBy,
            null
        );
    }

    /**
     * Log payment failure
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logFailure(
        UUID paymentId,
        BigDecimal amount,
        String currency,
        String errorMessage,
        Object gatewayResponse,
        String initiatedBy
    ) {
        createAuditLog(
            paymentId,
            "FAIL",
            amount,
            currency,
            null,
            "FAILED",
            gatewayResponse,
            errorMessage,
            initiatedBy,
            null
        );
    }

    /**
     * Log payment cancellation
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logCancellation(
        Payment payment,
        String previousStatus,
        Object gatewayResponse,
        String initiatedBy
    ) {
        createAuditLog(
            payment.getId(),
            "CANCEL",
            payment.getAmount(),
            payment.getCurrency(),
            previousStatus,
            payment.getPaymentStatus().name(),
            gatewayResponse,
            null,
            initiatedBy,
            null
        );
    }

    /**
     * Log refund operation
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logRefund(
        Payment payment,
        BigDecimal refundAmount,
        Object gatewayResponse,
        String initiatedBy
    ) {
        createAuditLog(
            payment.getId(),
            "REFUND",
            refundAmount,
            payment.getCurrency(),
            "CAPTURED",
            payment.getPaymentStatus().name(),
            gatewayResponse,
            null,
            initiatedBy,
            null
        );
    }

    /**
     * Get audit history for a payment
     */
    public List<PaymentAudit> getAuditHistory(UUID paymentId) {
        return auditRepository.findByPaymentIdOrderByCreatedAtDesc(paymentId);
    }

    /**
     * Create audit log entry
     */
    private void createAuditLog(
        UUID paymentId,
        String action,
        BigDecimal amount,
        String currency,
        String previousStatus,
        String newStatus,
        Object gatewayResponse,
        String errorMessage,
        String initiatedBy,
        String ipAddress
    ) {
        try {
            String gatewayResponseJson = gatewayResponse != null
                ? objectMapper.writeValueAsString(gatewayResponse)
                : null;

            PaymentAudit audit = PaymentAudit.builder()
                .paymentId(paymentId)
                .action(action)
                .amount(amount)
                .currency(currency)
                .previousStatus(previousStatus)
                .newStatus(newStatus)
                .gatewayResponse(gatewayResponseJson)
                .errorMessage(errorMessage)
                .initiatedBy(initiatedBy != null ? initiatedBy : "SYSTEM")
                .ipAddress(ipAddress)
                .build();

            auditRepository.save(audit);

            log.info("Audit log created - Payment ID: {}, Action: {}, Status: {} -> {}",
                paymentId, action, previousStatus, newStatus);

        } catch (JsonProcessingException e) {
            log.error("Failed to serialize gateway response for audit log", e);
            // Still save audit without gateway response
            PaymentAudit audit = PaymentAudit.builder()
                .paymentId(paymentId)
                .action(action)
                .amount(amount)
                .currency(currency)
                .previousStatus(previousStatus)
                .newStatus(newStatus)
                .errorMessage(errorMessage)
                .initiatedBy(initiatedBy != null ? initiatedBy : "SYSTEM")
                .build();

            auditRepository.save(audit);
        } catch (Exception e) {
            log.error("Failed to create audit log for payment {}", paymentId, e);
            // Don't throw exception - audit failure shouldn't break main flow
        }
    }
}
