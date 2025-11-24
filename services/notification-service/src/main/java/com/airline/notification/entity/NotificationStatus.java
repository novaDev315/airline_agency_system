package com.airline.notification.entity;

/**
 * Enum representing the status of a notification.
 */
public enum NotificationStatus {
    /**
     * Notification is queued for sending
     */
    PENDING,

    /**
     * Notification has been sent to the provider
     */
    SENT,

    /**
     * Notification failed to send
     */
    FAILED,

    /**
     * Notification was delivered to recipient (confirmed by provider)
     */
    DELIVERED,

    /**
     * Notification permanently failed after max retries
     */
    DEAD_LETTER
}
