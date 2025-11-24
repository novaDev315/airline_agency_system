package com.airline.events;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.UUID;

/**
 * Base class for all Kafka events in the airline booking system.
 * <p>
 * Provides common fields and functionality for event tracking and correlation.
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public abstract class BaseEvent {

    /**
     * Unique identifier for this event.
     */
    private UUID eventId;

    /**
     * Timestamp when the event was created.
     */
    private Instant timestamp;

    /**
     * Version of the event schema for backward compatibility.
     */
    private String version;

    /**
     * Source service that generated the event.
     */
    private String source;

    /**
     * Correlation ID for distributed tracing.
     */
    private String correlationId;

    /**
     * User ID who triggered the event (if applicable).
     */
    private UUID userId;

    /**
     * Returns the event type name.
     *
     * @return the event type
     */
    public abstract String getEventType();

    /**
     * Returns the Kafka topic for this event.
     *
     * @return the topic name
     */
    public abstract String getTopic();

    /**
     * Initializes the event with default values.
     */
    protected void initializeDefaults() {
        if (this.eventId == null) {
            this.eventId = UUID.randomUUID();
        }
        if (this.timestamp == null) {
            this.timestamp = Instant.now();
        }
        if (this.version == null) {
            this.version = "1.0";
        }
    }
}
