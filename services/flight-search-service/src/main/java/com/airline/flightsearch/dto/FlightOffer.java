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
import java.util.List;

/**
 * Represents a complete flight offer returned from a search.
 * Contains all segments, pricing, and availability information.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Complete flight offer with pricing and availability")
public class FlightOffer implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "Unique offer identifier", example = "1")
    private String id;

    @Schema(description = "GDS provider source", example = "AMADEUS")
    private String source;

    @Schema(description = "Whether this offer requires instant ticketing", example = "false")
    @Builder.Default
    private boolean instantTicketingRequired = false;

    @Schema(description = "Whether this is a one-way offer (vs round-trip)", example = "true")
    @Builder.Default
    private boolean oneWay = false;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    @Schema(description = "Last date/time to purchase this fare", example = "2025-01-14T23:59:59")
    private LocalDateTime lastTicketingDate;

    @Schema(description = "Number of bookable seats remaining", example = "7")
    private int availableSeats;

    @Schema(description = "Outbound journey segments")
    private List<FlightSegment> outboundSegments;

    @Schema(description = "Return journey segments (null for one-way)")
    private List<FlightSegment> returnSegments;

    @Schema(description = "All segments in the itinerary (combines outbound + return)")
    private List<FlightSegment> segments;

    @Schema(description = "Pricing information")
    private Price price;

    @Schema(description = "Total number of stops for outbound journey", example = "1")
    private int numberOfStops;

    @Schema(description = "Total outbound journey duration", example = "PT5H30M")
    private Duration totalDuration;

    @Schema(description = "Total return journey duration (for round-trip)", example = "PT6H15M")
    private Duration returnDuration;

    @Schema(description = "Validating airline code (ticketing airline)", example = "AA")
    private String validatingAirlineCode;

    @Schema(description = "Validating airline name", example = "American Airlines")
    private String validatingAirlineName;

    @Schema(description = "All operating carriers in this itinerary")
    private List<String> operatingCarriers;

    @Schema(description = "Fare type", example = "PUBLISHED")
    private String fareType;

    @Schema(description = "Whether the fare is refundable", example = "false")
    @Builder.Default
    private boolean refundable = false;

    @Schema(description = "Whether changes are allowed", example = "true")
    @Builder.Default
    private boolean changeable = true;

    @Schema(description = "Baggage allowance description", example = "1 checked bag included")
    private String baggageAllowance;

    /**
     * Returns the first departure segment.
     */
    public FlightSegment getFirstSegment() {
        if (outboundSegments != null && !outboundSegments.isEmpty()) {
            return outboundSegments.get(0);
        }
        if (segments != null && !segments.isEmpty()) {
            return segments.get(0);
        }
        return null;
    }

    /**
     * Returns the last arrival segment of the outbound journey.
     */
    public FlightSegment getLastOutboundSegment() {
        if (outboundSegments != null && !outboundSegments.isEmpty()) {
            return outboundSegments.get(outboundSegments.size() - 1);
        }
        return null;
    }

    /**
     * Returns formatted total duration string.
     */
    public String getFormattedDuration() {
        if (totalDuration == null) {
            return "N/A";
        }
        long hours = totalDuration.toHours();
        long minutes = totalDuration.toMinutesPart();
        return String.format("%dh %dm", hours, minutes);
    }

    /**
     * Returns formatted return duration string.
     */
    public String getFormattedReturnDuration() {
        if (returnDuration == null) {
            return "N/A";
        }
        long hours = returnDuration.toHours();
        long minutes = returnDuration.toMinutesPart();
        return String.format("%dh %dm", hours, minutes);
    }

    /**
     * Checks if this is a direct (non-stop) flight.
     */
    public boolean isDirect() {
        return numberOfStops == 0;
    }

    /**
     * Returns the origin airport code.
     */
    public String getOrigin() {
        FlightSegment first = getFirstSegment();
        return first != null ? first.getDeparture().getIataCode() : null;
    }

    /**
     * Returns the destination airport code.
     */
    public String getDestination() {
        FlightSegment last = getLastOutboundSegment();
        return last != null ? last.getArrival().getIataCode() : null;
    }

    /**
     * Returns departure time of the first segment.
     */
    public LocalDateTime getDepartureTime() {
        FlightSegment first = getFirstSegment();
        return first != null ? first.getDepartureTime() : null;
    }

    /**
     * Returns arrival time of the last outbound segment.
     */
    public LocalDateTime getArrivalTime() {
        FlightSegment last = getLastOutboundSegment();
        return last != null ? last.getArrivalTime() : null;
    }
}
