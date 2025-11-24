package com.airline.payment.service;

import com.airline.payment.dto.PaymentRequest;
import com.airline.payment.dto.PaymentResponse;
import com.airline.payment.entity.Payment;
import com.airline.payment.entity.PaymentProvider;
import com.airline.payment.entity.PaymentStatus;
import com.airline.payment.exception.PaymentFailedException;
import com.airline.payment.exception.PaymentNotFoundException;
import com.airline.payment.kafka.PaymentEventProducer;
import com.airline.payment.mapper.PaymentMapper;
import com.airline.payment.repository.PaymentRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stripe.model.PaymentIntent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Main payment service orchestrating payment operations
 *
 * Handles:
 * - Payment authorization
 * - Payment capture
 * - Payment cancellation
 * - Payment retrieval
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final StripeService stripeService;
    private final PaymentAuditService auditService;
    private final PaymentEventProducer eventProducer;
    private final PaymentMapper paymentMapper;
    private final ObjectMapper objectMapper;

    /**
     * Authorize payment (hold funds without capturing)
     * This is called when a booking is created
     */
    @Transactional
    public PaymentResponse authorizePayment(PaymentRequest request, String ipAddress) {
        log.info("Authorizing payment for booking: {}, amount: {} {}",
            request.getBookingId(), request.getAmount(), request.getCurrency());

        try {
            // Prepare metadata
            Map<String, String> metadata = new HashMap<>();
            metadata.put("booking_id", request.getBookingId());
            metadata.put("customer_email", request.getCustomerEmail());
            if (request.getMetadata() != null) {
                metadata.putAll(request.getMetadata());
            }

            // Call Stripe to authorize payment
            Long amountInCents = stripeService.convertToCents(request.getAmount());
            PaymentIntent intent = stripeService.authorizePayment(
                request.getPaymentMethodId(),
                amountInCents,
                request.getCurrency(),
                request.getCustomerEmail(),
                metadata
            );

            // Extract payment method details
            String cardLastFour = null;
            String cardBrand = null;
            if (intent.getPaymentMethod() != null) {
                // In production, retrieve PaymentMethod object for full details
                // For now, we'll extract from charges if available
                cardLastFour = "****"; // Placeholder
                cardBrand = "card"; // Placeholder
            }

            // Create payment record
            Payment payment = Payment.builder()
                .bookingId(request.getBookingId())
                .paymentMethod(request.getPaymentMethod())
                .paymentProvider(PaymentProvider.STRIPE)
                .transactionId(intent.getId())
                .amount(request.getAmount())
                .currency(request.getCurrency().toUpperCase())
                .paymentStatus(determinePaymentStatus(intent.getStatus()))
                .cardLastFour(cardLastFour)
                .cardBrand(cardBrand)
                .customerEmail(request.getCustomerEmail())
                .customerName(request.getCustomerName())
                .authorizedAt(LocalDateTime.now())
                .metadata(serializeMetadata(metadata))
                .build();

            payment = paymentRepository.save(payment);

            // Audit log
            auditService.logAuthorization(payment, intent, "API", ipAddress);

            // Publish event
            if (payment.getPaymentStatus() == PaymentStatus.AUTHORIZED) {
                eventProducer.publishPaymentAuthorized(payment);
            } else if (payment.getPaymentStatus() == PaymentStatus.FAILED) {
                eventProducer.publishPaymentFailed(payment, intent.getLastPaymentError() != null
                    ? intent.getLastPaymentError().getMessage()
                    : "Authorization failed");
            }

            // Build response
            PaymentResponse response = paymentMapper.toPaymentResponse(payment);
            response.setClientSecret(intent.getClientSecret());
            response.setRequiresAction("requires_action".equals(intent.getStatus()));

            log.info("Payment authorized successfully - ID: {}, Status: {}",
                payment.getId(), payment.getPaymentStatus());

            return response;

        } catch (PaymentFailedException e) {
            log.error("Payment authorization failed for booking {}: {}",
                request.getBookingId(), e.getMessage());

            // Log failure in audit
            Payment failedPayment = Payment.builder()
                .bookingId(request.getBookingId())
                .paymentMethod(request.getPaymentMethod())
                .paymentProvider(PaymentProvider.STRIPE)
                .transactionId("failed_" + UUID.randomUUID())
                .amount(request.getAmount())
                .currency(request.getCurrency().toUpperCase())
                .paymentStatus(PaymentStatus.FAILED)
                .customerEmail(request.getCustomerEmail())
                .failureReason(e.getMessage())
                .failedAt(LocalDateTime.now())
                .build();

            failedPayment = paymentRepository.save(failedPayment);
            auditService.logFailure(failedPayment.getId(), request.getAmount(),
                request.getCurrency(), e.getMessage(), null, "API");
            eventProducer.publishPaymentFailed(failedPayment, e.getMessage());

            throw e;
        }
    }

    /**
     * Capture authorized payment
     * This is called when a booking is confirmed
     */
    @Transactional
    public PaymentResponse capturePayment(UUID paymentId, String initiatedBy) {
        log.info("Capturing payment: {}", paymentId);

        Payment payment = paymentRepository.findById(paymentId)
            .orElseThrow(() -> new PaymentNotFoundException("Payment not found", paymentId));

        if (!payment.canCapture()) {
            throw new PaymentFailedException(
                "Payment cannot be captured. Current status: " + payment.getPaymentStatus(),
                payment.getTransactionId(),
                "invalid_payment_status"
            );
        }

        String previousStatus = payment.getPaymentStatus().name();

        try {
            // Capture via Stripe
            PaymentIntent captured = stripeService.capturePayment(payment.getTransactionId());

            // Update payment record
            payment.setPaymentStatus(PaymentStatus.CAPTURED);
            payment.setCapturedAt(LocalDateTime.now());
            payment = paymentRepository.save(payment);

            // Audit log
            auditService.logCapture(payment, previousStatus, captured, initiatedBy);

            // Publish event
            eventProducer.publishPaymentCaptured(payment);

            log.info("Payment captured successfully - ID: {}", paymentId);

            return paymentMapper.toPaymentResponse(payment);

        } catch (PaymentFailedException e) {
            log.error("Payment capture failed for {}: {}", paymentId, e.getMessage());

            payment.setPaymentStatus(PaymentStatus.FAILED);
            payment.setFailureReason(e.getMessage());
            payment.setFailedAt(LocalDateTime.now());
            paymentRepository.save(payment);

            auditService.logFailure(payment.getId(), payment.getAmount(),
                payment.getCurrency(), e.getMessage(), null, initiatedBy);

            throw e;
        }
    }

    /**
     * Cancel authorized payment
     * This is called when a booking is cancelled before confirmation
     */
    @Transactional
    public PaymentResponse cancelPayment(UUID paymentId, String initiatedBy) {
        log.info("Cancelling payment: {}", paymentId);

        Payment payment = paymentRepository.findById(paymentId)
            .orElseThrow(() -> new PaymentNotFoundException("Payment not found", paymentId));

        if (!payment.canCancel()) {
            throw new PaymentFailedException(
                "Payment cannot be cancelled. Current status: " + payment.getPaymentStatus(),
                payment.getTransactionId(),
                "invalid_payment_status"
            );
        }

        String previousStatus = payment.getPaymentStatus().name();

        try {
            // Cancel via Stripe
            PaymentIntent cancelled = stripeService.cancelPayment(payment.getTransactionId());

            // Update payment record
            payment.setPaymentStatus(PaymentStatus.CANCELLED);
            payment = paymentRepository.save(payment);

            // Audit log
            auditService.logCancellation(payment, previousStatus, cancelled, initiatedBy);

            log.info("Payment cancelled successfully - ID: {}", paymentId);

            return paymentMapper.toPaymentResponse(payment);

        } catch (PaymentFailedException e) {
            log.error("Payment cancellation failed for {}: {}", paymentId, e.getMessage());
            throw e;
        }
    }

    /**
     * Get payment by ID
     */
    public PaymentResponse getPayment(UUID paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
            .orElseThrow(() -> new PaymentNotFoundException("Payment not found", paymentId));
        return paymentMapper.toPaymentResponse(payment);
    }

    /**
     * Get payments for a booking
     */
    public List<PaymentResponse> getPaymentsByBooking(String bookingId) {
        List<Payment> payments = paymentRepository.findByBookingIdOrderByCreatedAtDesc(bookingId);
        return payments.stream()
            .map(paymentMapper::toPaymentResponse)
            .toList();
    }

    /**
     * Determine payment status from Stripe status
     */
    private PaymentStatus determinePaymentStatus(String stripeStatus) {
        return switch (stripeStatus) {
            case "requires_capture" -> PaymentStatus.AUTHORIZED;
            case "succeeded" -> PaymentStatus.CAPTURED;
            case "requires_payment_method", "requires_confirmation" -> PaymentStatus.PENDING;
            case "canceled" -> PaymentStatus.CANCELLED;
            default -> PaymentStatus.FAILED;
        };
    }

    /**
     * Serialize metadata to JSON string
     */
    private String serializeMetadata(Map<String, String> metadata) {
        try {
            return objectMapper.writeValueAsString(metadata);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize metadata", e);
            return "{}";
        }
    }
}
