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
 * Kafka consumer for booking events.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class BookingEventConsumer {

    private final NotificationService notificationService;

    @KafkaListener(topics = "booking-events", groupId = "${spring.kafka.consumer.group-id}")
    public void consumeBookingEvent(Map<String, Object> event, Acknowledgment acknowledgment) {
        try {
            String eventType = (String) event.get("eventType");
            log.info("Received booking event: {}", eventType);

            switch (eventType) {
                case "BOOKING_CREATED":
                    handleBookingCreated(event);
                    break;
                case "BOOKING_CONFIRMED":
                    handleBookingConfirmed(event);
                    break;
                case "BOOKING_CANCELLED":
                    handleBookingCancelled(event);
                    break;
                default:
                    log.warn("Unknown booking event type: {}", eventType);
            }

            acknowledgment.acknowledge();
        } catch (Exception e) {
            log.error("Error processing booking event", e);
            // Don't acknowledge - message will be reprocessed
        }
    }

    private void handleBookingCreated(Map<String, Object> event) {
        String userEmail = (String) event.get("userEmail");
        UUID userId = UUID.fromString((String) event.get("userId"));
        String bookingReference = (String) event.get("bookingReference");

        Map<String, Object> templateVariables = new HashMap<>();
        templateVariables.put("bookingReference", bookingReference);
        templateVariables.put("passengerName", event.get("passengerName"));
        templateVariables.put("flightNumber", event.get("flightNumber"));
        templateVariables.put("departureCity", event.get("departureCity"));
        templateVariables.put("arrivalCity", event.get("arrivalCity"));
        templateVariables.put("departureTime", event.get("departureTime"));
        templateVariables.put("arrivalTime", event.get("arrivalTime"));
        templateVariables.put("totalAmount", event.get("totalAmount"));

        EmailRequest emailRequest = EmailRequest.builder()
            .userId(userId)
            .to(userEmail)
            .subject("Booking Created - " + bookingReference)
            .templateType(TemplateType.BOOKING_CONFIRMATION.name())
            .templateVariables(templateVariables)
            .metadata(event)
            .build();

        notificationService.sendEmail(emailRequest);
        log.info("Booking created notification sent for booking: {}", bookingReference);
    }

    private void handleBookingConfirmed(Map<String, Object> event) {
        String userEmail = (String) event.get("userEmail");
        UUID userId = UUID.fromString((String) event.get("userId"));
        String bookingReference = (String) event.get("bookingReference");

        Map<String, Object> templateVariables = new HashMap<>();
        templateVariables.put("bookingReference", bookingReference);
        templateVariables.put("passengerName", event.get("passengerName"));
        templateVariables.put("flightNumber", event.get("flightNumber"));
        templateVariables.put("departureCity", event.get("departureCity"));
        templateVariables.put("arrivalCity", event.get("arrivalCity"));
        templateVariables.put("departureTime", event.get("departureTime"));
        templateVariables.put("arrivalTime", event.get("arrivalTime"));
        templateVariables.put("seatNumber", event.get("seatNumber"));
        templateVariables.put("boardingPass", event.get("boardingPass"));

        EmailRequest emailRequest = EmailRequest.builder()
            .userId(userId)
            .to(userEmail)
            .subject("Booking Confirmed - " + bookingReference)
            .templateType(TemplateType.BOOKING_CONFIRMATION.name())
            .templateVariables(templateVariables)
            .metadata(event)
            .build();

        notificationService.sendEmail(emailRequest);
        log.info("Booking confirmed notification sent for booking: {}", bookingReference);
    }

    private void handleBookingCancelled(Map<String, Object> event) {
        String userEmail = (String) event.get("userEmail");
        UUID userId = UUID.fromString((String) event.get("userId"));
        String bookingReference = (String) event.get("bookingReference");

        Map<String, Object> templateVariables = new HashMap<>();
        templateVariables.put("bookingReference", bookingReference);
        templateVariables.put("passengerName", event.get("passengerName"));
        templateVariables.put("cancellationDate", event.get("cancellationDate"));
        templateVariables.put("refundAmount", event.get("refundAmount"));
        templateVariables.put("refundTimeline", "7-10 business days");

        EmailRequest emailRequest = EmailRequest.builder()
            .userId(userId)
            .to(userEmail)
            .subject("Booking Cancelled - " + bookingReference)
            .templateType(TemplateType.BOOKING_CANCELLED.name())
            .templateVariables(templateVariables)
            .metadata(event)
            .build();

        notificationService.sendEmail(emailRequest);
        log.info("Booking cancelled notification sent for booking: {}", bookingReference);
    }
}
