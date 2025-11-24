package com.airline.events.notification;

import com.airline.events.BaseEvent;
import com.airline.events.EventTopics;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.util.Map;
import java.util.UUID;

/**
 * Event published to request sending a notification.
 * <p>
 * Used for decoupled notification processing via message queue.
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class NotificationRequestEvent extends BaseEvent {

    private static final String EVENT_TYPE = "NOTIFICATION_REQUEST";

    /**
     * Unique notification request ID.
     */
    private UUID notificationId;

    /**
     * Type of notification (e.g., BOOKING_CONFIRMATION, PAYMENT_RECEIPT).
     */
    private String notificationType;

    /**
     * Channel to send notification (EMAIL, SMS, PUSH).
     */
    private NotificationChannel channel;

    /**
     * Recipient email address (for email notifications).
     */
    private String recipientEmail;

    /**
     * Recipient phone number (for SMS notifications).
     */
    private String recipientPhone;

    /**
     * Recipient user ID.
     */
    private UUID recipientUserId;

    /**
     * Email subject (for email notifications).
     */
    private String subject;

    /**
     * Template ID to use for rendering.
     */
    private String templateId;

    /**
     * Template variables for dynamic content.
     */
    private Map<String, Object> templateData;

    /**
     * Priority level (HIGH, NORMAL, LOW).
     */
    private NotificationPriority priority;

    /**
     * Related entity type (e.g., BOOKING, PAYMENT).
     */
    private String entityType;

    /**
     * Related entity ID.
     */
    private UUID entityId;

    /**
     * Locale for message localization.
     */
    private String locale;

    @Override
    public String getEventType() {
        return EVENT_TYPE;
    }

    @Override
    public String getTopic() {
        return EventTopics.NOTIFICATION_REQUEST;
    }

    /**
     * Notification delivery channel.
     */
    public enum NotificationChannel {
        EMAIL,
        SMS,
        PUSH,
        IN_APP
    }

    /**
     * Notification priority level.
     */
    public enum NotificationPriority {
        HIGH,
        NORMAL,
        LOW
    }
}
