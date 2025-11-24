package com.airline.payment.kafka;

import com.airline.payment.dto.PaymentRequest;
import com.airline.payment.entity.PaymentMethod;
import com.airline.payment.service.PaymentService;
import com.airline.payment.service.RefundService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

/**
 * Kafka consumer for booking events
 * Listens to booking-events topic and triggers payment operations
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class BookingEventConsumer {

    private final PaymentService paymentService;
    private final RefundService refundService;
    private final ObjectMapper objectMapper;

    /**
     * Handle booking created event
     * Auto-authorize payment when booking is created
     */
    @KafkaListener(
        topics = "booking-events",
        groupId = "${spring.kafka.consumer.group-id}",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void handleBookingEvent(Map<String, Object> event, Acknowledgment acknowledgment) {
        try {
            String eventType = (String) event.get("eventType");
            log.info("Received booking event: {}", eventType);

            switch (eventType) {
                case "BookingCreatedEvent" -> handleBookingCreated(event);
                case "BookingConfirmedEvent" -> handleBookingConfirmed(event);
                case "BookingCancelledEvent" -> handleBookingCancelled(event);
                default -> log.debug("Ignoring event type: {}", eventType);
            }

            // Manually acknowledge successful processing
            acknowledgment.acknowledge();

        } catch (Exception e) {
            log.error("Error processing booking event", e);
            // Don't acknowledge - message will be retried
            throw new RuntimeException("Failed to process booking event", e);
        }
    }

    /**
     * Handle booking created event - authorize payment
     */
    private void handleBookingCreated(Map<String, Object> event) {
        try {
            String bookingId = (String) event.get("bookingId");
            String paymentMethodId = (String) event.get("paymentMethodId");
            BigDecimal amount = new BigDecimal(event.get("totalAmount").toString());
            String currency = (String) event.getOrDefault("currency", "USD");
            String customerEmail = (String) event.get("customerEmail");
            String customerName = (String) event.get("customerName");

            log.info("Auto-authorizing payment for booking: {}", bookingId);

            PaymentRequest request = PaymentRequest.builder()
                .bookingId(bookingId)
                .paymentMethodId(paymentMethodId)
                .amount(amount)
                .currency(currency)
                .customerEmail(customerEmail)
                .customerName(customerName)
                .paymentMethod(PaymentMethod.CREDIT_CARD)
                .build();

            paymentService.authorizePayment(request, "SYSTEM");

            log.info("Payment authorized successfully for booking: {}", bookingId);

        } catch (Exception e) {
            log.error("Failed to auto-authorize payment for booking", e);
            // Let exception propagate to trigger retry
            throw e;
        }
    }

    /**
     * Handle booking confirmed event - capture payment
     */
    private void handleBookingConfirmed(Map<String, Object> event) {
        try {
            String bookingId = (String) event.get("bookingId");
            String paymentIdStr = (String) event.get("paymentId");

            log.info("Auto-capturing payment for booking: {}", bookingId);

            UUID paymentId = UUID.fromString(paymentIdStr);
            paymentService.capturePayment(paymentId, "SYSTEM");

            log.info("Payment captured successfully for booking: {}", bookingId);

        } catch (Exception e) {
            log.error("Failed to auto-capture payment for booking", e);
            throw e;
        }
    }

    /**
     * Handle booking cancelled event - initiate refund or cancel authorization
     */
    private void handleBookingCancelled(Map<String, Object> event) {
        try {
            String bookingId = (String) event.get("bookingId");
            String paymentIdStr = (String) event.get("paymentId");
            String paymentStatus = (String) event.get("paymentStatus");
            String cancellationReason = (String) event.getOrDefault("reason",
                "Booking cancelled by customer");

            log.info("Processing payment for cancelled booking: {}, payment status: {}",
                bookingId, paymentStatus);

            UUID paymentId = UUID.fromString(paymentIdStr);

            // If payment was captured, process refund
            if ("CAPTURED".equals(paymentStatus)) {
                refundService.processFullRefund(paymentId, cancellationReason, "SYSTEM");
                log.info("Refund processed for cancelled booking: {}", bookingId);
            }
            // If payment was only authorized, cancel the authorization
            else if ("AUTHORIZED".equals(paymentStatus)) {
                paymentService.cancelPayment(paymentId, "SYSTEM");
                log.info("Payment authorization cancelled for booking: {}", bookingId);
            }

        } catch (Exception e) {
            log.error("Failed to process payment for cancelled booking", e);
            throw e;
        }
    }
}
