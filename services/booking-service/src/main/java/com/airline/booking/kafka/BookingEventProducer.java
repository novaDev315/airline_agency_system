package com.airline.booking.kafka;

import com.airline.booking.kafka.event.BookingCancelledEvent;
import com.airline.booking.kafka.event.BookingConfirmedEvent;
import com.airline.booking.kafka.event.BookingCreatedEvent;
import com.airline.booking.kafka.event.PaymentRequestEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/**
 * Kafka producer for booking events
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class BookingEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    private static final String BOOKING_EVENTS_TOPIC = "booking-events";
    private static final String PAYMENT_EVENTS_TOPIC = "payment-events";

    /**
     * Publish booking created event
     */
    public void publishBookingCreated(BookingCreatedEvent event) {
        log.info("Publishing BookingCreatedEvent for booking: {}", event.getBookingId());
        sendEvent(BOOKING_EVENTS_TOPIC, event.getBookingId().toString(), event);
    }

    /**
     * Publish booking confirmed event
     */
    public void publishBookingConfirmed(BookingConfirmedEvent event) {
        log.info("Publishing BookingConfirmedEvent for booking: {}", event.getBookingId());
        sendEvent(BOOKING_EVENTS_TOPIC, event.getBookingId().toString(), event);
    }

    /**
     * Publish booking cancelled event
     */
    public void publishBookingCancelled(BookingCancelledEvent event) {
        log.info("Publishing BookingCancelledEvent for booking: {}", event.getBookingId());
        sendEvent(BOOKING_EVENTS_TOPIC, event.getBookingId().toString(), event);
    }

    /**
     * Publish payment request event
     */
    public void publishPaymentRequest(PaymentRequestEvent event) {
        log.info("Publishing PaymentRequestEvent for booking: {}", event.getBookingId());
        sendEvent(PAYMENT_EVENTS_TOPIC, event.getBookingId().toString(), event);
    }

    /**
     * Send event to Kafka topic
     */
    private void sendEvent(String topic, String key, Object event) {
        CompletableFuture<SendResult<String, Object>> future = kafkaTemplate.send(topic, key, event);

        future.whenComplete((result, ex) -> {
            if (ex == null) {
                log.info("Event sent successfully to topic {}: key={}, partition={}, offset={}",
                    topic, key, result.getRecordMetadata().partition(), result.getRecordMetadata().offset());
            } else {
                log.error("Failed to send event to topic {}: key={}", topic, key, ex);
            }
        });
    }
}
