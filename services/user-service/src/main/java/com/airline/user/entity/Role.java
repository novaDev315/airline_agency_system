package com.airline.user.entity;

/**
 * Enumeration representing user roles in the airline booking system.
 * Defines the access levels and permissions hierarchy.
 */
public enum Role {

    /**
     * Standard customer role with basic booking and profile management permissions.
     */
    CUSTOMER,

    /**
     * Travel agent role with extended permissions for managing customer bookings
     * and accessing agency-specific features.
     */
    AGENT,

    /**
     * Administrator role with full system access including user management,
     * system configuration, and reporting capabilities.
     */
    ADMIN
}
