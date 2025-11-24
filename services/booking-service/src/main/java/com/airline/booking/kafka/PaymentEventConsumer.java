package com.airline.booking.kafka;

import com.airline.booking.kafka.event.PaymentAuthorizedEvent;
import com.airline.booking.kafka.event.PaymentFailedEvent;
import com.airline.booking.service.SagaOrchestratorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Kafka consumer for payment events
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentEventConsumer {

    private final SagaOrchestratorService sagaOrchestratorService;

    /**
     * Handle payment authorized event
     */
    @KafkaListener(
        topics = "payment-events",
        groupId = "${spring.kafka.consumer.group-id}",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void handlePaymentAuthorized(PaymentAuthorizedEvent event) {
        log.info("Received PaymentAuthorizedEvent for booking: {}", event.getBookingId());
        try {
            sagaOrchestratorService.handlePaymentAuthorized(event);
        } catch (Exception e) {
            log.error("Error processing PaymentAuthorizedEvent for booking: {}", event.getBookingId(), e);
            // In production, implement retry logic or dead-letter queue
        }
    }

    /**
     * Handle payment failed event
     */
    @KafkaListener(
        topics = "payment-events",
        groupId = "${spring.kafka.consumer.group-id}",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void handlePaymentFailed(PaymentFailedEvent event) {
        log.info("Received PaymentFailedEvent for booking: {}", event.getBookingId());
        try {
            sagaOrchestratorService.handlePaymentFailed(event);
        } catch (Exception e) {
            log.error("Error processing PaymentFailedEvent for booking: {}", event.getBookingId(), e);
            // In production, implement retry logic or dead-letter queue
        }
    }
}
