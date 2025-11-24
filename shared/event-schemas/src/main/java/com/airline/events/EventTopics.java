package com.airline.events;

/**
 * Kafka topic constants for all events in the airline booking system.
 */
public final class EventTopics {

    private EventTopics() {
        // Utility class, prevent instantiation
    }

    // ============================================================
    // Booking Events
    // ============================================================

    /**
     * Topic for booking created events.
     */
    public static final String BOOKING_CREATED = "airline.booking.created";

    /**
     * Topic for booking confirmed events.
     */
    public static final String BOOKING_CONFIRMED = "airline.booking.confirmed";

    /**
     * Topic for booking cancelled events.
     */
    public static final String BOOKING_CANCELLED = "airline.booking.cancelled";

    /**
     * Topic for booking updated events.
     */
    public static final String BOOKING_UPDATED = "airline.booking.updated";

    // ============================================================
    // Payment Events
    // ============================================================

    /**
     * Topic for payment authorized events.
     */
    public static final String PAYMENT_AUTHORIZED = "airline.payment.authorized";

    /**
     * Topic for payment captured events.
     */
    public static final String PAYMENT_CAPTURED = "airline.payment.captured";

    /**
     * Topic for payment failed events.
     */
    public static final String PAYMENT_FAILED = "airline.payment.failed";

    /**
     * Topic for payment refunded events.
     */
    public static final String PAYMENT_REFUNDED = "airline.payment.refunded";

    // ============================================================
    // Notification Events
    // ============================================================

    /**
     * Topic for notification request events.
     */
    public static final String NOTIFICATION_REQUEST = "airline.notification.request";

    /**
     * Topic for notification sent events.
     */
    public static final String NOTIFICATION_SENT = "airline.notification.sent";

    /**
     * Topic for notification failed events.
     */
    public static final String NOTIFICATION_FAILED = "airline.notification.failed";

    // ============================================================
    // User Events
    // ============================================================

    /**
     * Topic for user registration events.
     */
    public static final String USER_REGISTERED = "airline.user.registered";

    /**
     * Topic for user profile updated events.
     */
    public static final String USER_UPDATED = "airline.user.updated";

    // ============================================================
    // Flight Events
    // ============================================================

    /**
     * Topic for flight search events (for analytics).
     */
    public static final String FLIGHT_SEARCHED = "airline.flight.searched";

    /**
     * Topic for flight price change events.
     */
    public static final String FLIGHT_PRICE_CHANGED = "airline.flight.price-changed";
}
