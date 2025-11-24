package com.airline.flightsearch.mapper;

import com.airline.flightsearch.dto.*;
import org.mapstruct.*;

import java.time.Duration;
import java.util.List;

/**
 * MapStruct mapper for flight-related DTOs.
 * Provides mapping between external API formats and internal representations.
 */
@Mapper(componentModel = "spring",
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE,
        unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface FlightMapper {

    /**
     * Maps a FlightOffer to a simplified summary for list views.
     */
    @Mapping(target = "priceTotal", source = "price.total")
    @Mapping(target = "priceCurrency", source = "price.currency")
    @Mapping(target = "origin", expression = "java(getOriginCode(offer))")
    @Mapping(target = "destination", expression = "java(getDestinationCode(offer))")
    @Mapping(target = "departureTime", expression = "java(getDepartureTime(offer))")
    @Mapping(target = "arrivalTime", expression = "java(getArrivalTime(offer))")
    @Mapping(target = "durationMinutes", expression = "java(getDurationMinutes(offer))")
    FlightOfferSummary toSummary(FlightOffer offer);

    /**
     * Maps a list of FlightOffers to summaries.
     */
    List<FlightOfferSummary> toSummaries(List<FlightOffer> offers);

    /**
     * Updates an existing FlightOffer with new data.
     */
    void updateFlightOffer(@MappingTarget FlightOffer target, FlightOffer source);

    /**
     * Copies FlightSegment data.
     */
    FlightSegment copySegment(FlightSegment source);

    /**
     * Copies Airport data.
     */
    Airport copyAirport(Airport source);

    /**
     * Copies Price data.
     */
    Price copyPrice(Price source);

    // Default helper methods for complex mappings

    /**
     * Gets origin airport code from offer.
     */
    default String getOriginCode(FlightOffer offer) {
        if (offer.getOutboundSegments() != null && !offer.getOutboundSegments().isEmpty()) {
            FlightSegment first = offer.getOutboundSegments().get(0);
            if (first.getDeparture() != null) {
                return first.getDeparture().getIataCode();
            }
        }
        return null;
    }

    /**
     * Gets destination airport code from offer.
     */
    default String getDestinationCode(FlightOffer offer) {
        if (offer.getOutboundSegments() != null && !offer.getOutboundSegments().isEmpty()) {
            FlightSegment last = offer.getOutboundSegments()
                    .get(offer.getOutboundSegments().size() - 1);
            if (last.getArrival() != null) {
                return last.getArrival().getIataCode();
            }
        }
        return null;
    }

    /**
     * Gets departure time string from offer.
     */
    default String getDepartureTime(FlightOffer offer) {
        if (offer.getOutboundSegments() != null && !offer.getOutboundSegments().isEmpty()) {
            FlightSegment first = offer.getOutboundSegments().get(0);
            if (first.getDepartureTime() != null) {
                return first.getDepartureTime().toString();
            }
        }
        return null;
    }

    /**
     * Gets arrival time string from offer.
     */
    default String getArrivalTime(FlightOffer offer) {
        if (offer.getOutboundSegments() != null && !offer.getOutboundSegments().isEmpty()) {
            FlightSegment last = offer.getOutboundSegments()
                    .get(offer.getOutboundSegments().size() - 1);
            if (last.getArrivalTime() != null) {
                return last.getArrivalTime().toString();
            }
        }
        return null;
    }

    /**
     * Gets total duration in minutes.
     */
    default Long getDurationMinutes(FlightOffer offer) {
        if (offer.getTotalDuration() != null) {
            return offer.getTotalDuration().toMinutes();
        }
        return null;
    }

    /**
     * Formats duration to human-readable string.
     */
    default String formatDuration(Duration duration) {
        if (duration == null) {
            return null;
        }
        long hours = duration.toHours();
        long minutes = duration.toMinutesPart();
        return String.format("%dh %dm", hours, minutes);
    }

    /**
     * Simplified flight offer for list displays.
     */
    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    class FlightOfferSummary {
        private String id;
        private String origin;
        private String destination;
        private String departureTime;
        private String arrivalTime;
        private Long durationMinutes;
        private int numberOfStops;
        private java.math.BigDecimal priceTotal;
        private String priceCurrency;
        private String validatingAirlineCode;
        private int availableSeats;
        private boolean instantTicketingRequired;
    }
}
