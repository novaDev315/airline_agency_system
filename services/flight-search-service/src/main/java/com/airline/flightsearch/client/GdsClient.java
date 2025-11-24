package com.airline.flightsearch.client;

import com.airline.flightsearch.dto.Airport;
import com.airline.flightsearch.dto.FlightOffer;
import com.airline.flightsearch.dto.FlightSearchRequest;
import com.airline.flightsearch.dto.FlightSearchResponse;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Interface for Global Distribution System (GDS) client implementations.
 * Defines the contract for flight search operations across different GDS providers.
 */
public interface GdsClient {

    /**
     * Returns the name of the GDS provider.
     *
     * @return Provider name (e.g., "AMADEUS", "SABRE", "MOCK")
     */
    String getProviderName();

    /**
     * Searches for available flights based on the given criteria.
     *
     * @param request Search parameters
     * @return CompletableFuture containing matching flight offers
     */
    CompletableFuture<List<FlightOffer>> searchFlights(FlightSearchRequest request);

    /**
     * Retrieves a specific flight offer by ID.
     *
     * @param offerId The unique offer identifier
     * @return Optional containing the flight offer if found
     */
    Optional<FlightOffer> getFlightOffer(String offerId);

    /**
     * Retrieves airport information by IATA code.
     *
     * @param iataCode 3-letter IATA airport code
     * @return Optional containing airport information if found
     */
    Optional<Airport> getAirport(String iataCode);

    /**
     * Retrieves all supported airports.
     *
     * @return List of all airports
     */
    List<Airport> getAllAirports();

    /**
     * Retrieves all supported airlines.
     *
     * @return List of airline information
     */
    List<FlightSearchResponse.AirlineInfo> getAllAirlines();

    /**
     * Checks if this GDS client is available/healthy.
     *
     * @return true if the client is operational
     */
    boolean isHealthy();

    /**
     * Returns the priority of this client for load balancing.
     * Lower values indicate higher priority.
     *
     * @return Priority value (0 = highest priority)
     */
    default int getPriority() {
        return 100;
    }
}
