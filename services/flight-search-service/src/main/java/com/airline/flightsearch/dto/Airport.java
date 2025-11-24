package com.airline.flightsearch.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Represents airport information used in flight segments.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Airport information")
public class Airport implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "IATA 3-letter airport code", example = "JFK")
    private String iataCode;

    @Schema(description = "Airport name", example = "John F. Kennedy International Airport")
    private String name;

    @Schema(description = "City name", example = "New York")
    private String city;

    @Schema(description = "Country code (ISO 2-letter)", example = "US")
    private String countryCode;

    @Schema(description = "Country name", example = "United States")
    private String countryName;

    @Schema(description = "Terminal information", example = "Terminal 4")
    private String terminal;

    @Schema(description = "Gate information", example = "B32")
    private String gate;

    @Schema(description = "Airport timezone", example = "America/New_York")
    private String timezone;

    @Schema(description = "Latitude coordinate", example = "40.6413")
    private Double latitude;

    @Schema(description = "Longitude coordinate", example = "-73.7781")
    private Double longitude;

    /**
     * Returns formatted location string (City, Country).
     */
    public String getFormattedLocation() {
        return String.format("%s, %s", city, countryName);
    }

    /**
     * Returns display name with code.
     */
    public String getDisplayName() {
        return String.format("%s (%s)", name, iataCode);
    }
}
