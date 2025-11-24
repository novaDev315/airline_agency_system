package com.airline.payment.service;

import com.airline.payment.dto.RefundRequest;
import com.airline.payment.dto.RefundResponse;
import com.airline.payment.entity.Payment;
import com.airline.payment.entity.PaymentStatus;
import com.airline.payment.exception.PaymentNotFoundException;
import com.airline.payment.exception.RefundFailedException;
import com.airline.payment.kafka.PaymentEventProducer;
import com.airline.payment.repository.PaymentRepository;
import com.stripe.model.Refund;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Service for handling refund operations
 *
 * Supports:
 * - Full refunds
 * - Partial refunds
 * - Refund validation
 * - Refund history tracking
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RefundService {

    private final PaymentRepository paymentRepository;
    private final StripeService stripeService;
    private final PaymentAuditService auditService;
    private final PaymentEventProducer eventProducer;

    /**
     * Process refund for a payment
     *
     * @param paymentId Payment to refund
     * @param request Refund request with amount and reason
     * @param initiatedBy User or system initiating refund
     * @return RefundResponse with refund details
     */
    @Transactional
    public RefundResponse processRefund(UUID paymentId, RefundRequest request, String initiatedBy) {
        log.info("Processing refund for payment: {}, amount: {}",
            paymentId, request.getAmount());

        // Retrieve payment
        Payment payment = paymentRepository.findById(paymentId)
            .orElseThrow(() -> new PaymentNotFoundException("Payment not found", paymentId));

        // Validate refund
        validateRefund(payment, request.getAmount());

        try {
            // Calculate amount in cents
            Long refundAmountCents = stripeService.convertToCents(request.getAmount());

            // Process refund via Stripe
            Refund refund = stripeService.refundPayment(
                payment.getTransactionId(),
                refundAmountCents,
                request.getReason()
            );

            // Update payment record
            BigDecimal currentRefunded = payment.getRefundedAmount() != null
                ? payment.getRefundedAmount()
                : BigDecimal.ZERO;

            BigDecimal newRefundedAmount = currentRefunded.add(request.getAmount());
            payment.setRefundedAmount(newRefundedAmount);

            // Update status if fully refunded
            if (newRefundedAmount.compareTo(payment.getAmount()) >= 0) {
                payment.setPaymentStatus(PaymentStatus.REFUNDED);
                payment.setRefundedAt(LocalDateTime.now());
            }

            payment = paymentRepository.save(payment);

            // Audit log
            auditService.logRefund(payment, request.getAmount(), refund, initiatedBy);

            // Publish event
            eventProducer.publishRefundCompleted(payment, request.getAmount(), refund.getId());

            // Build response
            RefundResponse response = RefundResponse.builder()
                .paymentId(payment.getId())
                .refundId(refund.getId())
                .amount(request.getAmount())
                .currency(payment.getCurrency())
                .status(refund.getStatus())
                .reason(request.getReason())
                .refundedAt(LocalDateTime.now())
                .totalRefundedAmount(newRefundedAmount)
                .remainingRefundableAmount(payment.getRemainingRefundableAmount())
                .build();

            log.info("Refund processed successfully - Payment ID: {}, Refund ID: {}, Amount: {}",
                paymentId, refund.getId(), request.getAmount());

            return response;

        } catch (RefundFailedException e) {
            log.error("Refund failed for payment {}: {}", paymentId, e.getMessage());

            // Audit failure
            auditService.logFailure(payment.getId(), request.getAmount(),
                payment.getCurrency(), e.getMessage(), null, initiatedBy);

            throw e;
        }
    }

    /**
     * Process full refund for a payment
     */
    @Transactional
    public RefundResponse processFullRefund(UUID paymentId, String reason, String initiatedBy) {
        Payment payment = paymentRepository.findById(paymentId)
            .orElseThrow(() -> new PaymentNotFoundException("Payment not found", paymentId));

        BigDecimal refundAmount = payment.getRemainingRefundableAmount();

        RefundRequest request = RefundRequest.builder()
            .amount(refundAmount)
            .reason(reason)
            .customerRequested(false)
            .build();

        return processRefund(paymentId, request, initiatedBy);
    }

    /**
     * Get refund status for a payment
     */
    public RefundResponse getRefundStatus(UUID paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
            .orElseThrow(() -> new PaymentNotFoundException("Payment not found", paymentId));

        return RefundResponse.builder()
            .paymentId(payment.getId())
            .totalRefundedAmount(payment.getRefundedAmount())
            .remainingRefundableAmount(payment.getRemainingRefundableAmount())
            .status(payment.getPaymentStatus().name())
            .currency(payment.getCurrency())
            .refundedAt(payment.getRefundedAt())
            .build();
    }

    /**
     * Validate if refund is possible
     */
    private void validateRefund(Payment payment, BigDecimal refundAmount) {
        // Check if payment can be refunded
        if (!payment.canRefund()) {
            throw new RefundFailedException(
                "Payment cannot be refunded. Current status: " + payment.getPaymentStatus(),
                payment.getId().toString(),
                null
            );
        }

        // Check if refund amount is valid
        if (refundAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RefundFailedException(
                "Refund amount must be greater than zero",
                payment.getId().toString(),
                null
            );
        }

        // Check if refund amount exceeds remaining refundable amount
        BigDecimal remainingRefundable = payment.getRemainingRefundableAmount();
        if (refundAmount.compareTo(remainingRefundable) > 0) {
            throw new RefundFailedException(
                String.format("Refund amount %.2f exceeds remaining refundable amount %.2f",
                    refundAmount, remainingRefundable),
                payment.getId().toString(),
                null
            );
        }

        log.info("Refund validation passed for payment: {}, amount: {}",
            payment.getId(), refundAmount);
    }
}
