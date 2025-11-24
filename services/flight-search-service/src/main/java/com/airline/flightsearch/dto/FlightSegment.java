package com.airline.flightsearch.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Represents a single flight segment within an itinerary.
 * A flight offer may contain multiple segments for connecting flights.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Individual flight segment information")
public class FlightSegment implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "Segment identifier", example = "1")
    private String id;

    @Schema(description = "Operating carrier airline code", example = "AA")
    private String carrierCode;

    @Schema(description = "Operating carrier airline name", example = "American Airlines")
    private String carrierName;

    @Schema(description = "Flight number", example = "1234")
    private String flightNumber;

    @Schema(description = "Aircraft type code", example = "738")
    private String aircraftCode;

    @Schema(description = "Aircraft type description", example = "Boeing 737-800")
    private String aircraftDescription;

    @Schema(description = "Departure airport information")
    private Airport departure;

    @Schema(description = "Arrival airport information")
    private Airport arrival;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    @Schema(description = "Departure date and time", example = "2025-01-15T08:30:00")
    private LocalDateTime departureTime;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    @Schema(description = "Arrival date and time", example = "2025-01-15T11:45:00")
    private LocalDateTime arrivalTime;

    @Schema(description = "Flight duration in ISO-8601 format", example = "PT3H15M")
    private Duration duration;

    @Schema(description = "Number of stops in this segment", example = "0")
    @Builder.Default
    private int numberOfStops = 0;

    @Schema(description = "Cabin class", example = "ECONOMY")
    private String cabin;

    @Schema(description = "Fare basis code", example = "YOWUS")
    private String fareBasis;

    @Schema(description = "Booking class", example = "Y")
    private String bookingClass;

    @Schema(description = "Operating carrier if different from marketing carrier", example = "AA")
    private String operatingCarrierCode;

    @Schema(description = "Whether this is a codeshare flight", example = "false")
    @Builder.Default
    private boolean codeshare = false;

    /**
     * Returns formatted duration string (e.g., "3h 15m").
     */
    public String getFormattedDuration() {
        if (duration == null) {
            return "N/A";
        }
        long hours = duration.toHours();
        long minutes = duration.toMinutesPart();
        return String.format("%dh %dm", hours, minutes);
    }

    /**
     * Returns the full flight identifier (carrier + number).
     */
    public String getFullFlightNumber() {
        return carrierCode + flightNumber;
    }
}
