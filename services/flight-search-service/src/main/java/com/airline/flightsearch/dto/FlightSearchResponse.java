package com.airline.flightsearch.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Response DTO for flight search operations.
 * Contains all matching flight offers and metadata.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Flight search response with offers and metadata")
public class FlightSearchResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "List of matching flight offers")
    private List<FlightOffer> offers;

    @Schema(description = "Total number of offers found", example = "15")
    private int totalOffers;

    @Schema(description = "Search metadata")
    private SearchMetadata metadata;

    @Schema(description = "Dictionary data (airports, airlines, aircraft)")
    private DictionaryData dictionaries;

    /**
     * Search metadata containing information about the search operation.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Search operation metadata")
    public static class SearchMetadata implements Serializable {

        private static final long serialVersionUID = 1L;

        @Schema(description = "Unique search request ID for tracking", example = "srch-123e4567-e89b")
        private String searchId;

        @Schema(description = "Data source(s) queried", example = "AMADEUS")
        private String source;

        @Schema(description = "Whether results came from cache", example = "false")
        @Builder.Default
        private boolean fromCache = false;

        @Schema(description = "Search processing time in milliseconds", example = "1234")
        private long processingTimeMs;

        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        @Schema(description = "Timestamp of the search", example = "2025-01-15T10:30:00")
        private LocalDateTime searchTimestamp;

        @Schema(description = "Currency used for prices", example = "USD")
        private String currency;

        @Schema(description = "Original search request summary")
        private SearchRequestSummary request;

        @Schema(description = "Any warnings or notices")
        private List<String> warnings;
    }

    /**
     * Summary of the original search request for reference.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Summary of search parameters")
    public static class SearchRequestSummary implements Serializable {

        private static final long serialVersionUID = 1L;

        @Schema(description = "Origin airport code", example = "JFK")
        private String origin;

        @Schema(description = "Destination airport code", example = "LAX")
        private String destination;

        @Schema(description = "Departure date", example = "2025-01-15")
        private String departureDate;

        @Schema(description = "Return date for round-trip", example = "2025-01-22")
        private String returnDate;

        @Schema(description = "Number of passengers", example = "2")
        private int passengers;

        @Schema(description = "Travel class", example = "ECONOMY")
        private String travelClass;

        @Schema(description = "Non-stop filter applied", example = "false")
        private boolean nonStop;
    }

    /**
     * Dictionary data containing reference information for codes.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Reference data dictionaries")
    public static class DictionaryData implements Serializable {

        private static final long serialVersionUID = 1L;

        @Schema(description = "Airport information by IATA code")
        private Map<String, Airport> airports;

        @Schema(description = "Airline information by carrier code")
        private Map<String, AirlineInfo> airlines;

        @Schema(description = "Aircraft information by aircraft code")
        private Map<String, AircraftInfo> aircraft;
    }

    /**
     * Airline reference information.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Airline information")
    public static class AirlineInfo implements Serializable {

        private static final long serialVersionUID = 1L;

        @Schema(description = "IATA 2-letter airline code", example = "AA")
        private String code;

        @Schema(description = "Airline name", example = "American Airlines")
        private String name;

        @Schema(description = "Airline logo URL")
        private String logoUrl;
    }

    /**
     * Aircraft reference information.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Aircraft information")
    public static class AircraftInfo implements Serializable {

        private static final long serialVersionUID = 1L;

        @Schema(description = "IATA aircraft type code", example = "738")
        private String code;

        @Schema(description = "Aircraft type description", example = "Boeing 737-800")
        private String name;
    }

    /**
     * Creates an empty response indicating no flights found.
     */
    public static FlightSearchResponse empty(String searchId) {
        return FlightSearchResponse.builder()
                .offers(List.of())
                .totalOffers(0)
                .metadata(SearchMetadata.builder()
                        .searchId(searchId)
                        .searchTimestamp(LocalDateTime.now())
                        .warnings(List.of("No flights found matching your criteria"))
                        .build())
                .build();
    }

    /**
     * Creates a service unavailable response for circuit breaker fallback.
     */
    public static FlightSearchResponse serviceUnavailable() {
        return FlightSearchResponse.builder()
                .offers(List.of())
                .totalOffers(0)
                .metadata(SearchMetadata.builder()
                        .searchId("unavailable")
                        .searchTimestamp(LocalDateTime.now())
                        .warnings(List.of("Flight search service is temporarily unavailable. Please try again later."))
                        .build())
                .build();
    }
}
