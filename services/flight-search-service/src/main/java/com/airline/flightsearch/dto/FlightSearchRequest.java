package com.airline.flightsearch.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Request DTO for flight search operations.
 * Contains all parameters needed to search for available flights.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Flight search request parameters")
public class FlightSearchRequest {

    @NotBlank(message = "Origin location code is required")
    @Size(min = 3, max = 3, message = "Origin must be a valid 3-letter IATA airport code")
    @Pattern(regexp = "^[A-Z]{3}$", message = "Origin must be uppercase letters only")
    @Schema(description = "Origin airport IATA code", example = "JFK", required = true)
    private String originLocationCode;

    @NotBlank(message = "Destination location code is required")
    @Size(min = 3, max = 3, message = "Destination must be a valid 3-letter IATA airport code")
    @Pattern(regexp = "^[A-Z]{3}$", message = "Destination must be uppercase letters only")
    @Schema(description = "Destination airport IATA code", example = "LAX", required = true)
    private String destinationLocationCode;

    @NotNull(message = "Departure date is required")
    @FutureOrPresent(message = "Departure date must be today or in the future")
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "Departure date in YYYY-MM-DD format", example = "2025-01-15", required = true)
    private LocalDate departureDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "Return date for round-trip flights (null for one-way)", example = "2025-01-22")
    private LocalDate returnDate;

    @Min(value = 1, message = "At least 1 adult is required")
    @Max(value = 9, message = "Maximum 9 adults allowed")
    @Schema(description = "Number of adult passengers (12+ years)", example = "1", defaultValue = "1")
    @Builder.Default
    private int adults = 1;

    @Min(value = 0, message = "Children count cannot be negative")
    @Max(value = 9, message = "Maximum 9 children allowed")
    @Schema(description = "Number of child passengers (2-11 years)", example = "0", defaultValue = "0")
    @Builder.Default
    private int children = 0;

    @Min(value = 0, message = "Infants count cannot be negative")
    @Max(value = 4, message = "Maximum 4 infants allowed")
    @Schema(description = "Number of infant passengers (under 2 years)", example = "0", defaultValue = "0")
    @Builder.Default
    private int infants = 0;

    @Pattern(regexp = "^(ECONOMY|PREMIUM_ECONOMY|BUSINESS|FIRST)$", message = "Invalid travel class")
    @Schema(description = "Travel class", example = "ECONOMY", defaultValue = "ECONOMY",
            allowableValues = {"ECONOMY", "PREMIUM_ECONOMY", "BUSINESS", "FIRST"})
    @Builder.Default
    private String travelClass = "ECONOMY";

    @Schema(description = "Filter for non-stop flights only", example = "false", defaultValue = "false")
    @Builder.Default
    private boolean nonStop = false;

    @Pattern(regexp = "^[A-Z]{3}$", message = "Currency must be a valid 3-letter ISO currency code")
    @Schema(description = "Currency code for prices", example = "USD", defaultValue = "USD")
    @Builder.Default
    private String currencyCode = "USD";

    @Min(value = 1, message = "Max results must be at least 1")
    @Max(value = 100, message = "Max results cannot exceed 100")
    @Schema(description = "Maximum number of results to return", example = "20", defaultValue = "20")
    @Builder.Default
    private int maxResults = 20;

    /**
     * Validates that return date is after departure date for round-trip searches.
     */
    @AssertTrue(message = "Return date must be after departure date")
    @Schema(hidden = true)
    public boolean isReturnDateValid() {
        if (returnDate == null) {
            return true; // One-way trip is valid
        }
        return returnDate.isAfter(departureDate);
    }

    /**
     * Validates total passenger count does not exceed airline limits.
     */
    @AssertTrue(message = "Total passengers cannot exceed 9")
    @Schema(hidden = true)
    public boolean isTotalPassengersValid() {
        return (adults + children + infants) <= 9;
    }

    /**
     * Validates infants do not exceed adults (each infant needs an adult lap).
     */
    @AssertTrue(message = "Number of infants cannot exceed number of adults")
    @Schema(hidden = true)
    public boolean isInfantsValid() {
        return infants <= adults;
    }

    /**
     * Checks if this is a round-trip search.
     */
    public boolean isRoundTrip() {
        return returnDate != null;
    }

    /**
     * Returns total passenger count.
     */
    public int getTotalPassengers() {
        return adults + children + infants;
    }

    /**
     * Generates a cache key based on search parameters.
     */
    public String toCacheKey() {
        StringBuilder sb = new StringBuilder();
        sb.append("search:")
          .append(originLocationCode).append(":")
          .append(destinationLocationCode).append(":")
          .append(departureDate).append(":")
          .append(returnDate != null ? returnDate : "OW").append(":")
          .append(adults).append("a")
          .append(children).append("c")
          .append(infants).append("i:")
          .append(travelClass).append(":")
          .append(nonStop ? "NS" : "ALL").append(":")
          .append(currencyCode);
        return sb.toString();
    }
}
