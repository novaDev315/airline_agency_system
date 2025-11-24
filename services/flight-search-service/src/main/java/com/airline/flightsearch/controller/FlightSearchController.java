package com.airline.flightsearch.controller;

import com.airline.flightsearch.dto.*;
import com.airline.flightsearch.service.CacheService;
import com.airline.flightsearch.service.FlightSearchService;
import com.airline.flightsearch.service.GdsClientService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST controller for flight search operations.
 * Provides endpoints for searching flights, retrieving offers, and reference data.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/flights")
@RequiredArgsConstructor
@Tag(name = "Flight Search", description = "Flight search and availability operations")
public class FlightSearchController {

    private final FlightSearchService flightSearchService;
    private final GdsClientService gdsClientService;
    private final CacheService cacheService;

    /**
     * Searches for available flights based on the provided criteria.
     *
     * @param request Search parameters including origin, destination, dates, and passengers
     * @return List of matching flight offers with pricing
     */
    @PostMapping(value = "/search", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Search for flights",
            description = "Search for available flights based on origin, destination, dates, and passenger details"
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Successful search with matching flights",
                    content = @Content(schema = @Schema(implementation = FlightSearchResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid search parameters"
            ),
            @ApiResponse(
                    responseCode = "503",
                    description = "Flight search service temporarily unavailable"
            )
    })
    public ResponseEntity<FlightSearchResponse> searchFlights(
            @Valid @RequestBody FlightSearchRequest request) {

        log.info("Flight search request received: {} -> {} on {}",
                request.getOriginLocationCode(),
                request.getDestinationLocationCode(),
                request.getDepartureDate());

        FlightSearchResponse response = flightSearchService.searchFlights(request);

        log.info("Flight search completed: {} offers found, searchId={}",
                response.getTotalOffers(),
                response.getMetadata().getSearchId());

        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves a specific flight offer by its ID.
     *
     * @param offerId The unique identifier of the flight offer
     * @return The flight offer details
     */
    @GetMapping(value = "/{offerId}", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Get flight offer by ID",
            description = "Retrieve details of a specific flight offer"
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Flight offer found",
                    content = @Content(schema = @Schema(implementation = FlightOffer.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Flight offer not found or expired"
            )
    })
    public ResponseEntity<FlightOffer> getFlightOffer(
            @Parameter(description = "Flight offer ID", example = "abc12345")
            @PathVariable String offerId) {

        log.debug("Retrieving flight offer: {}", offerId);

        FlightOffer offer = flightSearchService.getFlightOffer(offerId);

        return ResponseEntity.ok(offer);
    }

    /**
     * Retrieves list of supported airports.
     *
     * @return List of airports with IATA codes and details
     */
    @GetMapping(value = "/airports", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Get airport list",
            description = "Retrieve list of all supported airports"
    )
    @ApiResponse(
            responseCode = "200",
            description = "List of airports"
    )
    public ResponseEntity<List<Airport>> getAirports() {
        log.debug("Retrieving airport list");

        List<Airport> airports = flightSearchService.getAirports();

        return ResponseEntity.ok(airports);
    }

    /**
     * Retrieves airport by IATA code.
     *
     * @param iataCode 3-letter IATA airport code
     * @return Airport details if found
     */
    @GetMapping(value = "/airports/{iataCode}", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Get airport by IATA code",
            description = "Retrieve details of a specific airport"
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Airport found",
                    content = @Content(schema = @Schema(implementation = Airport.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Airport not found"
            )
    })
    public ResponseEntity<Airport> getAirport(
            @Parameter(description = "IATA airport code", example = "JFK")
            @PathVariable String iataCode) {

        log.debug("Retrieving airport: {}", iataCode);

        return flightSearchService.getAirport(iataCode.toUpperCase())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Retrieves list of supported airlines.
     *
     * @return List of airlines with codes and names
     */
    @GetMapping(value = "/airlines", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Get airline list",
            description = "Retrieve list of all supported airlines"
    )
    @ApiResponse(
            responseCode = "200",
            description = "List of airlines"
    )
    public ResponseEntity<List<FlightSearchResponse.AirlineInfo>> getAirlines() {
        log.debug("Retrieving airline list");

        List<FlightSearchResponse.AirlineInfo> airlines = flightSearchService.getAirlines();

        return ResponseEntity.ok(airlines);
    }

    /**
     * Health check endpoint for the flight search service.
     *
     * @return Health status including GDS availability
     */
    @GetMapping(value = "/health", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Service health check",
            description = "Check the health status of the flight search service"
    )
    public ResponseEntity<Map<String, Object>> health() {
        boolean gdsHealthy = gdsClientService.isAnyClientHealthy();
        CacheService.CacheStats cacheStats = cacheService.getCacheStats();

        Map<String, Object> health = Map.of(
                "status", gdsHealthy ? "UP" : "DEGRADED",
                "gds", Map.of(
                        "healthy", gdsHealthy,
                        "provider", gdsClientService.getPrimaryProvider(),
                        "clients", gdsClientService.getClientsHealth()
                ),
                "cache", Map.of(
                        "searchEntries", cacheStats.searchEntries(),
                        "offerEntries", cacheStats.offerEntries(),
                        "airportEntries", cacheStats.airportEntries()
                )
        );

        HttpStatus status = gdsHealthy ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE;
        return ResponseEntity.status(status).body(health);
    }

    /**
     * Cache management endpoint - clear search cache.
     * Should be protected in production.
     */
    @DeleteMapping("/cache/search")
    @Operation(
            summary = "Clear search cache",
            description = "Clear all cached search results (admin operation)"
    )
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clearSearchCache() {
        log.info("Clearing search cache");
        cacheService.clearSearchCache();
    }

    /**
     * Cache management endpoint - clear offer cache.
     * Should be protected in production.
     */
    @DeleteMapping("/cache/offers")
    @Operation(
            summary = "Clear offer cache",
            description = "Clear all cached flight offers (admin operation)"
    )
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clearOfferCache() {
        log.info("Clearing offer cache");
        cacheService.clearOfferCache();
    }

    /**
     * Get cache statistics.
     */
    @GetMapping("/cache/stats")
    @Operation(
            summary = "Get cache statistics",
            description = "Retrieve cache statistics including entry counts"
    )
    public ResponseEntity<CacheService.CacheStats> getCacheStats() {
        return ResponseEntity.ok(cacheService.getCacheStats());
    }
}
