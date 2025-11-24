package com.airline.payment.kafka;

import com.airline.payment.entity.Payment;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Kafka producer for payment events
 * Publishes payment lifecycle events to payment-events topic
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentEventProducer {

    private static final String TOPIC_PAYMENT_EVENTS = "payment-events";

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ObjectMapper objectMapper;

    /**
     * Publish payment authorized event
     */
    public void publishPaymentAuthorized(Payment payment) {
        Map<String, Object> event = Map.of(
            "eventType", "PaymentAuthorizedEvent",
            "paymentId", payment.getId().toString(),
            "bookingId", payment.getBookingId(),
            "transactionId", payment.getTransactionId(),
            "amount", payment.getAmount(),
            "currency", payment.getCurrency(),
            "status", payment.getPaymentStatus().name(),
            "authorizedAt", payment.getAuthorizedAt().toString(),
            "timestamp", LocalDateTime.now().toString()
        );

        sendEvent(payment.getBookingId(), event);
        log.info("Published PaymentAuthorizedEvent for booking: {}", payment.getBookingId());
    }

    /**
     * Publish payment captured event
     */
    public void publishPaymentCaptured(Payment payment) {
        Map<String, Object> event = Map.of(
            "eventType", "PaymentCapturedEvent",
            "paymentId", payment.getId().toString(),
            "bookingId", payment.getBookingId(),
            "transactionId", payment.getTransactionId(),
            "amount", payment.getAmount(),
            "currency", payment.getCurrency(),
            "status", payment.getPaymentStatus().name(),
            "capturedAt", payment.getCapturedAt().toString(),
            "timestamp", LocalDateTime.now().toString()
        );

        sendEvent(payment.getBookingId(), event);
        log.info("Published PaymentCapturedEvent for booking: {}", payment.getBookingId());
    }

    /**
     * Publish payment failed event
     */
    public void publishPaymentFailed(Payment payment, String errorMessage) {
        Map<String, Object> event = new HashMap<>();
        event.put("eventType", "PaymentFailedEvent");
        event.put("paymentId", payment.getId().toString());
        event.put("bookingId", payment.getBookingId());
        event.put("transactionId", payment.getTransactionId());
        event.put("amount", payment.getAmount());
        event.put("currency", payment.getCurrency());
        event.put("status", payment.getPaymentStatus().name());
        event.put("errorMessage", errorMessage);
        event.put("failedAt", payment.getFailedAt() != null
            ? payment.getFailedAt().toString()
            : LocalDateTime.now().toString());
        event.put("timestamp", LocalDateTime.now().toString());

        sendEvent(payment.getBookingId(), event);
        log.info("Published PaymentFailedEvent for booking: {}", payment.getBookingId());
    }

    /**
     * Publish refund completed event
     */
    public void publishRefundCompleted(Payment payment, BigDecimal refundAmount, String refundId) {
        Map<String, Object> event = Map.of(
            "eventType", "RefundCompletedEvent",
            "paymentId", payment.getId().toString(),
            "bookingId", payment.getBookingId(),
            "transactionId", payment.getTransactionId(),
            "refundId", refundId,
            "refundAmount", refundAmount,
            "totalRefundedAmount", payment.getRefundedAmount(),
            "currency", payment.getCurrency(),
            "status", payment.getPaymentStatus().name(),
            "refundedAt", payment.getRefundedAt() != null
                ? payment.getRefundedAt().toString()
                : LocalDateTime.now().toString(),
            "timestamp", LocalDateTime.now().toString()
        );

        sendEvent(payment.getBookingId(), event);
        log.info("Published RefundCompletedEvent for booking: {}, amount: {}",
            payment.getBookingId(), refundAmount);
    }

    /**
     * Send event to Kafka topic
     */
    private void sendEvent(String key, Map<String, Object> event) {
        CompletableFuture<SendResult<String, Object>> future =
            kafkaTemplate.send(TOPIC_PAYMENT_EVENTS, key, event);

        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to publish event to Kafka - Key: {}, Event: {}",
                    key, event.get("eventType"), ex);
            } else {
                log.debug("Event published successfully - Topic: {}, Partition: {}, Offset: {}, Key: {}",
                    result.getRecordMetadata().topic(),
                    result.getRecordMetadata().partition(),
                    result.getRecordMetadata().offset(),
                    key);
            }
        });
    }
}
