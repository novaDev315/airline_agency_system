package com.airline.payment.controller;

import com.airline.payment.config.StripeConfig;
import com.airline.payment.entity.Payment;
import com.airline.payment.entity.PaymentStatus;
import com.airline.payment.kafka.PaymentEventProducer;
import com.airline.payment.repository.PaymentRepository;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;
import com.stripe.model.PaymentIntent;
import com.stripe.net.Webhook;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Webhook controller for handling Stripe webhook events
 *
 * Handles:
 * - payment_intent.succeeded
 * - payment_intent.payment_failed
 * - charge.refunded
 * - payment_intent.canceled
 *
 * Security:
 * - Verifies webhook signature using Stripe webhook secret
 * - Validates event authenticity before processing
 */
@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
@Slf4j
public class WebhookController {

    private final StripeConfig stripeConfig;
    private final PaymentRepository paymentRepository;
    private final PaymentEventProducer eventProducer;

    /**
     * Handle Stripe webhook events
     * Stripe sends events when payment status changes
     *
     * @param payload Raw webhook payload
     * @param signatureHeader Stripe signature header for verification
     * @return HTTP 200 if processed successfully
     */
    @PostMapping("/webhook")
    public ResponseEntity<String> handleStripeWebhook(
        @RequestBody String payload,
        @RequestHeader("Stripe-Signature") String signatureHeader
    ) {
        log.info("Received Stripe webhook");

        Event event;

        try {
            // Verify webhook signature
            event = Webhook.constructEvent(
                payload,
                signatureHeader,
                stripeConfig.getWebhookSecret()
            );

            log.info("Webhook signature verified - Event type: {}, ID: {}",
                event.getType(), event.getId());

        } catch (SignatureVerificationException e) {
            log.error("Invalid webhook signature", e);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body("Invalid signature");
        } catch (Exception e) {
            log.error("Error parsing webhook", e);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body("Error parsing webhook");
        }

        // Handle different event types
        try {
            switch (event.getType()) {
                case "payment_intent.succeeded" -> handlePaymentIntentSucceeded(event);
                case "payment_intent.payment_failed" -> handlePaymentIntentFailed(event);
                case "payment_intent.canceled" -> handlePaymentIntentCanceled(event);
                case "charge.refunded" -> handleChargeRefunded(event);
                default -> log.debug("Unhandled webhook event type: {}", event.getType());
            }

            return ResponseEntity.ok("Webhook processed");

        } catch (Exception e) {
            log.error("Error processing webhook event: {}", event.getType(), e);
            // Return 200 to prevent Stripe from retrying
            // Log error for manual investigation
            return ResponseEntity.ok("Webhook received but processing failed");
        }
    }

    /**
     * Handle payment_intent.succeeded event
     * Payment was successfully captured
     */
    private void handlePaymentIntentSucceeded(Event event) {
        PaymentIntent paymentIntent = (PaymentIntent) event.getDataObjectDeserializer()
            .getObject()
            .orElseThrow(() -> new RuntimeException("Failed to deserialize PaymentIntent"));

        log.info("Handling payment_intent.succeeded - Intent ID: {}", paymentIntent.getId());

        Optional<Payment> paymentOpt = paymentRepository.findByTransactionId(paymentIntent.getId());

        if (paymentOpt.isPresent()) {
            Payment payment = paymentOpt.get();

            if (payment.getPaymentStatus() != PaymentStatus.CAPTURED) {
                payment.setPaymentStatus(PaymentStatus.CAPTURED);
                payment.setCapturedAt(LocalDateTime.now());
                paymentRepository.save(payment);

                eventProducer.publishPaymentCaptured(payment);
                log.info("Payment marked as captured from webhook - Payment ID: {}",
                    payment.getId());
            }
        } else {
            log.warn("Payment not found for webhook event - Intent ID: {}",
                paymentIntent.getId());
        }
    }

    /**
     * Handle payment_intent.payment_failed event
     * Payment failed (e.g., insufficient funds, card declined)
     */
    private void handlePaymentIntentFailed(Event event) {
        PaymentIntent paymentIntent = (PaymentIntent) event.getDataObjectDeserializer()
            .getObject()
            .orElseThrow(() -> new RuntimeException("Failed to deserialize PaymentIntent"));

        log.info("Handling payment_intent.payment_failed - Intent ID: {}", paymentIntent.getId());

        Optional<Payment> paymentOpt = paymentRepository.findByTransactionId(paymentIntent.getId());

        if (paymentOpt.isPresent()) {
            Payment payment = paymentOpt.get();

            String errorMessage = paymentIntent.getLastPaymentError() != null
                ? paymentIntent.getLastPaymentError().getMessage()
                : "Payment failed";

            payment.setPaymentStatus(PaymentStatus.FAILED);
            payment.setFailureReason(errorMessage);
            payment.setFailedAt(LocalDateTime.now());
            paymentRepository.save(payment);

            eventProducer.publishPaymentFailed(payment, errorMessage);
            log.info("Payment marked as failed from webhook - Payment ID: {}, Reason: {}",
                payment.getId(), errorMessage);
        } else {
            log.warn("Payment not found for webhook event - Intent ID: {}",
                paymentIntent.getId());
        }
    }

    /**
     * Handle payment_intent.canceled event
     * Payment authorization was cancelled
     */
    private void handlePaymentIntentCanceled(Event event) {
        PaymentIntent paymentIntent = (PaymentIntent) event.getDataObjectDeserializer()
            .getObject()
            .orElseThrow(() -> new RuntimeException("Failed to deserialize PaymentIntent"));

        log.info("Handling payment_intent.canceled - Intent ID: {}", paymentIntent.getId());

        Optional<Payment> paymentOpt = paymentRepository.findByTransactionId(paymentIntent.getId());

        if (paymentOpt.isPresent()) {
            Payment payment = paymentOpt.get();

            if (payment.getPaymentStatus() != PaymentStatus.CANCELLED) {
                payment.setPaymentStatus(PaymentStatus.CANCELLED);
                paymentRepository.save(payment);

                log.info("Payment marked as cancelled from webhook - Payment ID: {}",
                    payment.getId());
            }
        } else {
            log.warn("Payment not found for webhook event - Intent ID: {}",
                paymentIntent.getId());
        }
    }

    /**
     * Handle charge.refunded event
     * Charge was refunded
     */
    private void handleChargeRefunded(Event event) {
        log.info("Handling charge.refunded event");

        // Extract charge data
        // In a full implementation, we would:
        // 1. Extract charge ID and refund amount
        // 2. Find associated payment
        // 3. Update refund status
        // 4. Publish refund event

        // For now, just log the event as refunds are primarily handled via API
        log.debug("Charge refunded webhook received - event ID: {}", event.getId());
    }
}
