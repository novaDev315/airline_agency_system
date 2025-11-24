package com.airline.notification.kafka;

import com.airline.notification.dto.EmailRequest;
import com.airline.notification.service.NotificationService;
import com.airline.notification.template.TemplateType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Kafka consumer for payment events.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentEventConsumer {

    private final NotificationService notificationService;

    @KafkaListener(topics = "payment-events", groupId = "${spring.kafka.consumer.group-id}")
    public void consumePaymentEvent(Map<String, Object> event, Acknowledgment acknowledgment) {
        try {
            String eventType = (String) event.get("eventType");
            log.info("Received payment event: {}", eventType);

            switch (eventType) {
                case "PAYMENT_CAPTURED":
                    handlePaymentCaptured(event);
                    break;
                case "REFUND_COMPLETED":
                    handleRefundCompleted(event);
                    break;
                default:
                    log.warn("Unknown payment event type: {}", eventType);
            }

            acknowledgment.acknowledge();
        } catch (Exception e) {
            log.error("Error processing payment event", e);
            // Don't acknowledge - message will be reprocessed
        }
    }

    private void handlePaymentCaptured(Map<String, Object> event) {
        String userEmail = (String) event.get("userEmail");
        UUID userId = UUID.fromString((String) event.get("userId"));
        String transactionId = (String) event.get("transactionId");

        Map<String, Object> templateVariables = new HashMap<>();
        templateVariables.put("transactionId", transactionId);
        templateVariables.put("amount", event.get("amount"));
        templateVariables.put("currency", event.get("currency"));
        templateVariables.put("paymentMethod", event.get("paymentMethod"));
        templateVariables.put("last4Digits", event.get("last4Digits"));
        templateVariables.put("transactionDate", event.get("transactionDate"));
        templateVariables.put("bookingReference", event.get("bookingReference"));
        templateVariables.put("baseFare", event.get("baseFare"));
        templateVariables.put("taxes", event.get("taxes"));
        templateVariables.put("fees", event.get("fees"));

        EmailRequest emailRequest = EmailRequest.builder()
            .userId(userId)
            .to(userEmail)
            .subject("Payment Receipt - " + transactionId)
            .templateType(TemplateType.PAYMENT_RECEIPT.name())
            .templateVariables(templateVariables)
            .metadata(event)
            .build();

        notificationService.sendEmail(emailRequest);
        log.info("Payment receipt sent for transaction: {}", transactionId);
    }

    private void handleRefundCompleted(Map<String, Object> event) {
        String userEmail = (String) event.get("userEmail");
        UUID userId = UUID.fromString((String) event.get("userId"));
        String refundId = (String) event.get("refundId");

        Map<String, Object> templateVariables = new HashMap<>();
        templateVariables.put("refundId", refundId);
        templateVariables.put("refundAmount", event.get("refundAmount"));
        templateVariables.put("currency", event.get("currency"));
        templateVariables.put("refundDate", event.get("refundDate"));
        templateVariables.put("bookingReference", event.get("bookingReference"));
        templateVariables.put("originalTransactionId", event.get("originalTransactionId"));

        EmailRequest emailRequest = EmailRequest.builder()
            .userId(userId)
            .to(userEmail)
            .subject("Refund Confirmation - " + refundId)
            .templateType(TemplateType.REFUND_CONFIRMATION.name())
            .templateVariables(templateVariables)
            .metadata(event)
            .build();

        notificationService.sendEmail(emailRequest);
        log.info("Refund confirmation sent for refund: {}", refundId);
    }
}
