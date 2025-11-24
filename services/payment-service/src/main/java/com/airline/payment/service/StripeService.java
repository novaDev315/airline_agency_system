package com.airline.payment.service;

import com.airline.payment.config.StripeConfig;
import com.airline.payment.exception.PaymentFailedException;
import com.airline.payment.exception.RefundFailedException;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.model.Refund;
import com.stripe.param.PaymentIntentCaptureParams;
import com.stripe.param.PaymentIntentCreateParams;
import com.stripe.param.RefundCreateParams;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * Service for direct integration with Stripe API
 *
 * Handles:
 * - Payment authorization (creating PaymentIntent with manual capture)
 * - Payment capture
 * - Refunds
 * - Payment cancellation
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class StripeService {

    private final StripeConfig stripeConfig;

    /**
     * Authorize payment (hold funds without capturing)
     * Creates a PaymentIntent with capture_method=manual
     *
     * @param paymentMethodId Stripe payment method ID from frontend tokenization
     * @param amount Amount in smallest currency unit (cents for USD)
     * @param currency Currency code (USD, EUR, etc.)
     * @param customerEmail Customer email
     * @param metadata Additional metadata for tracking
     * @return PaymentIntent with authorization details
     */
    public PaymentIntent authorizePayment(
        String paymentMethodId,
        Long amount,
        String currency,
        String customerEmail,
        Map<String, String> metadata
    ) {
        try {
            log.info("Authorizing payment for amount: {} {}, customer: {}",
                amount, currency, customerEmail);

            PaymentIntentCreateParams params = PaymentIntentCreateParams.builder()
                .setAmount(amount)
                .setCurrency(currency.toLowerCase())
                .setPaymentMethod(paymentMethodId)
                .setCaptureMethod(PaymentIntentCreateParams.CaptureMethod.MANUAL)
                .setConfirm(true) // Automatically confirm the payment intent
                .setReceiptEmail(customerEmail)
                .putAllMetadata(metadata != null ? metadata : new HashMap<>())
                .setReturnUrl("https://airline-booking.example.com/payment/return") // For 3D Secure
                .build();

            PaymentIntent intent = PaymentIntent.create(params);

            log.info("Payment authorized successfully - Intent ID: {}, Status: {}",
                intent.getId(), intent.getStatus());

            return intent;

        } catch (StripeException e) {
            log.error("Stripe authorization failed: {}", e.getMessage(), e);
            throw new PaymentFailedException(
                "Payment authorization failed: " + e.getUserMessage(),
                null,
                e.getCode(),
                e
            );
        }
    }

    /**
     * Capture an authorized payment
     * Transfers funds from customer to merchant account
     *
     * @param paymentIntentId Stripe PaymentIntent ID
     * @return Updated PaymentIntent
     */
    public PaymentIntent capturePayment(String paymentIntentId) {
        try {
            log.info("Capturing payment - Intent ID: {}", paymentIntentId);

            PaymentIntent intent = PaymentIntent.retrieve(paymentIntentId);

            if (!"requires_capture".equals(intent.getStatus())) {
                throw new PaymentFailedException(
                    "Payment cannot be captured. Current status: " + intent.getStatus(),
                    paymentIntentId,
                    "invalid_payment_status"
                );
            }

            PaymentIntentCaptureParams params = PaymentIntentCaptureParams.builder().build();
            PaymentIntent captured = intent.capture(params);

            log.info("Payment captured successfully - Intent ID: {}, Amount: {}",
                captured.getId(), captured.getAmount());

            return captured;

        } catch (StripeException e) {
            log.error("Stripe capture failed for intent {}: {}", paymentIntentId, e.getMessage(), e);
            throw new PaymentFailedException(
                "Payment capture failed: " + e.getUserMessage(),
                paymentIntentId,
                e.getCode(),
                e
            );
        }
    }

    /**
     * Cancel an authorized payment
     * Releases the hold on customer funds
     *
     * @param paymentIntentId Stripe PaymentIntent ID
     * @return Cancelled PaymentIntent
     */
    public PaymentIntent cancelPayment(String paymentIntentId) {
        try {
            log.info("Cancelling payment - Intent ID: {}", paymentIntentId);

            PaymentIntent intent = PaymentIntent.retrieve(paymentIntentId);
            PaymentIntent cancelled = intent.cancel();

            log.info("Payment cancelled successfully - Intent ID: {}", cancelled.getId());

            return cancelled;

        } catch (StripeException e) {
            log.error("Stripe cancellation failed for intent {}: {}", paymentIntentId, e.getMessage(), e);
            throw new PaymentFailedException(
                "Payment cancellation failed: " + e.getUserMessage(),
                paymentIntentId,
                e.getCode(),
                e
            );
        }
    }

    /**
     * Process refund for a captured payment
     * Supports both full and partial refunds
     *
     * @param paymentIntentId Stripe PaymentIntent ID
     * @param amount Amount to refund (null for full refund)
     * @param reason Reason for refund
     * @return Refund object
     */
    public Refund refundPayment(String paymentIntentId, Long amount, String reason) {
        try {
            log.info("Processing refund - Intent ID: {}, Amount: {}, Reason: {}",
                paymentIntentId, amount, reason);

            RefundCreateParams.Builder builder = RefundCreateParams.builder()
                .setPaymentIntent(paymentIntentId)
                .setReason(RefundCreateParams.Reason.REQUESTED_BY_CUSTOMER);

            if (amount != null) {
                builder.setAmount(amount); // Partial refund
            }
            // If amount is null, Stripe will refund the full amount

            Refund refund = Refund.create(builder.build());

            log.info("Refund processed successfully - Refund ID: {}, Amount: {}, Status: {}",
                refund.getId(), refund.getAmount(), refund.getStatus());

            return refund;

        } catch (StripeException e) {
            log.error("Stripe refund failed for intent {}: {}", paymentIntentId, e.getMessage(), e);
            throw new RefundFailedException(
                "Refund failed: " + e.getUserMessage(),
                paymentIntentId,
                null,
                e
            );
        }
    }

    /**
     * Retrieve payment intent details
     *
     * @param paymentIntentId Stripe PaymentIntent ID
     * @return PaymentIntent object
     */
    public PaymentIntent retrievePaymentIntent(String paymentIntentId) {
        try {
            return PaymentIntent.retrieve(paymentIntentId);
        } catch (StripeException e) {
            log.error("Failed to retrieve payment intent {}: {}", paymentIntentId, e.getMessage());
            throw new PaymentFailedException(
                "Failed to retrieve payment details",
                paymentIntentId,
                e.getCode(),
                e
            );
        }
    }

    /**
     * Convert amount from BigDecimal to cents (smallest currency unit)
     * Stripe expects amounts in cents (for USD) or smallest unit for other currencies
     *
     * @param amount Amount in standard currency units
     * @return Amount in cents
     */
    public Long convertToCents(BigDecimal amount) {
        return amount.multiply(BigDecimal.valueOf(100)).longValue();
    }

    /**
     * Convert amount from cents to BigDecimal
     *
     * @param cents Amount in cents
     * @return Amount in standard currency units
     */
    public BigDecimal convertFromCents(Long cents) {
        return BigDecimal.valueOf(cents).divide(BigDecimal.valueOf(100));
    }
}
