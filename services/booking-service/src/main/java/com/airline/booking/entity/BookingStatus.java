package com.airline.booking.entity;

/**
 * Booking status enumeration following the booking lifecycle
 */
public enum BookingStatus {
    /**
     * Initial state when booking is created
     */
    INITIATED,

    /**
     * Passenger details have been provided
     */
    PASSENGER_DETAILS,

    /**
     * Waiting for payment authorization
     */
    PAYMENT_PENDING,

    /**
     * Payment has been authorized
     */
    PAYMENT_AUTHORIZED,

    /**
     * Ticket is being issued with GDS
     */
    TICKETING,

    /**
     * Booking is confirmed and ticket issued
     */
    CONFIRMED,

    /**
     * Booking has been cancelled
     */
    CANCELLED,

    /**
     * Refund is being processed
     */
    REFUND_PENDING,

    /**
     * Refund has been completed
     */
    REFUNDED
}
