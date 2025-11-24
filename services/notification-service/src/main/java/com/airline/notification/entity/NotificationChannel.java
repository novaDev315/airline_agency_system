package com.airline.notification.entity;

/**
 * Enum representing the communication channels for notifications.
 */
public enum NotificationChannel {
    /**
     * Email notification via SendGrid
     */
    EMAIL,

    /**
     * SMS notification via Twilio
     */
    SMS,

    /**
     * Push notification (future implementation)
     */
    PUSH
}
