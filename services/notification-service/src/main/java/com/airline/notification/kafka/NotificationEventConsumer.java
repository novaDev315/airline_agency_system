package com.airline.notification.kafka;

import com.airline.notification.dto.EmailRequest;
import com.airline.notification.dto.SmsRequest;
import com.airline.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

/**
 * Generic Kafka consumer for notification request events.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationEventConsumer {

    private final NotificationService notificationService;

    @KafkaListener(topics = "notification-events", groupId = "${spring.kafka.consumer.group-id}")
    public void consumeNotificationEvent(Map<String, Object> event, Acknowledgment acknowledgment) {
        try {
            String channel = (String) event.get("channel");
            log.info("Received notification event for channel: {}", channel);

            switch (channel) {
                case "EMAIL":
                    handleEmailNotification(event);
                    break;
                case "SMS":
                    handleSmsNotification(event);
                    break;
                default:
                    log.warn("Unknown notification channel: {}", channel);
            }

            acknowledgment.acknowledge();
        } catch (Exception e) {
            log.error("Error processing notification event", e);
            // Don't acknowledge - message will be reprocessed
        }
    }

    @SuppressWarnings("unchecked")
    private void handleEmailNotification(Map<String, Object> event) {
        UUID userId = event.get("userId") != null ?
            UUID.fromString((String) event.get("userId")) : null;
        String to = (String) event.get("to");
        String subject = (String) event.get("subject");
        String content = (String) event.get("content");
        String templateType = (String) event.get("templateType");
        Map<String, Object> templateVariables =
            (Map<String, Object>) event.get("templateVariables");
        Map<String, Object> metadata =
            (Map<String, Object>) event.get("metadata");

        EmailRequest emailRequest = EmailRequest.builder()
            .userId(userId)
            .to(to)
            .subject(subject)
            .content(content)
            .templateType(templateType)
            .templateVariables(templateVariables)
            .metadata(metadata)
            .build();

        notificationService.sendEmail(emailRequest);
        log.info("Generic email notification sent to: {}", to);
    }

    @SuppressWarnings("unchecked")
    private void handleSmsNotification(Map<String, Object> event) {
        UUID userId = event.get("userId") != null ?
            UUID.fromString((String) event.get("userId")) : null;
        String to = (String) event.get("to");
        String message = (String) event.get("message");
        String templateType = (String) event.get("templateType");
        Map<String, Object> templateVariables =
            (Map<String, Object>) event.get("templateVariables");
        Map<String, Object> metadata =
            (Map<String, Object>) event.get("metadata");

        SmsRequest smsRequest = SmsRequest.builder()
            .userId(userId)
            .to(to)
            .message(message)
            .templateType(templateType)
            .templateVariables(templateVariables)
            .metadata(metadata)
            .build();

        notificationService.sendSms(smsRequest);
        log.info("Generic SMS notification sent to: {}", to);
    }
}
