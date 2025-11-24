package com.airline.flightsearch.service;

import com.airline.flightsearch.client.GdsClient;
import com.airline.flightsearch.dto.Airport;
import com.airline.flightsearch.dto.FlightOffer;
import com.airline.flightsearch.dto.FlightSearchRequest;
import com.airline.flightsearch.dto.FlightSearchResponse;
import com.airline.flightsearch.exception.GdsServiceException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Service that manages GDS client interactions with resilience patterns.
 * Implements circuit breaker, retry, and time limiter for fault tolerance.
 */
@Slf4j
@Service
public class GdsClientService {

    private static final String GDS_CIRCUIT_BREAKER = "gds";

    private final List<GdsClient> gdsClients;
    private final CacheService cacheService;

    public GdsClientService(List<GdsClient> gdsClients, CacheService cacheService) {
        this.gdsClients = gdsClients.stream()
                .sorted(Comparator.comparingInt(GdsClient::getPriority))
                .toList();
        this.cacheService = cacheService;

        log.info("Initialized GdsClientService with {} clients: {}",
                gdsClients.size(),
                gdsClients.stream().map(GdsClient::getProviderName).toList());
    }

    /**
     * Searches for flights using available GDS clients with circuit breaker protection.
     *
     * @param request Search parameters
     * @return CompletableFuture containing flight offers
     */
    @CircuitBreaker(name = GDS_CIRCUIT_BREAKER, fallbackMethod = "searchFallback")
    @Retry(name = GDS_CIRCUIT_BREAKER)
    @TimeLimiter(name = GDS_CIRCUIT_BREAKER)
    public CompletableFuture<List<FlightOffer>> searchFlights(FlightSearchRequest request) {
        log.debug("Searching flights with GDS clients for: {} -> {} on {}",
                request.getOriginLocationCode(),
                request.getDestinationLocationCode(),
                request.getDepartureDate());

        // Try each client in priority order
        for (GdsClient client : gdsClients) {
            if (client.isHealthy()) {
                log.info("Using {} for flight search", client.getProviderName());
                return client.searchFlights(request)
                        .thenApply(offers -> {
                            log.info("{} returned {} offers",
                                    client.getProviderName(), offers.size());
                            return offers;
                        });
            }
        }

        // No healthy clients available
        return CompletableFuture.failedFuture(
                GdsServiceException.serviceUnavailable("ALL_GDS"));
    }

    /**
     * Fallback method when circuit breaker is open or all retries exhausted.
     * Returns cached results if available.
     */
    public CompletableFuture<List<FlightOffer>> searchFallback(
            FlightSearchRequest request, Throwable throwable) {

        log.warn("GDS search failed, attempting cache fallback: {}",
                throwable.getMessage());

        // Try to get cached results
        Optional<FlightSearchResponse> cached = cacheService.getCachedSearchResults(request);

        if (cached.isPresent() && cached.get().getOffers() != null) {
            log.info("Returning {} cached offers as fallback",
                    cached.get().getOffers().size());
            return CompletableFuture.completedFuture(cached.get().getOffers());
        }

        // No cache available, propagate the error
        log.error("No cached results available for fallback");
        return CompletableFuture.failedFuture(
                new GdsServiceException(
                        "Flight search service unavailable and no cached results found",
                        "ALL_GDS",
                        "SERVICE_UNAVAILABLE",
                        true,
                        throwable));
    }

    /**
     * Retrieves a specific flight offer by ID.
     *
     * @param offerId The offer ID to retrieve
     * @return Optional containing the offer if found
     */
    public Optional<FlightOffer> getFlightOffer(String offerId) {
        log.debug("Retrieving flight offer: {}", offerId);

        // First check cache
        Optional<FlightOffer> cached = cacheService.getCachedOffer(offerId);
        if (cached.isPresent()) {
            log.debug("Found offer {} in cache", offerId);
            return cached;
        }

        // Try each client
        for (GdsClient client : gdsClients) {
            if (client.isHealthy()) {
                Optional<FlightOffer> offer = client.getFlightOffer(offerId);
                if (offer.isPresent()) {
                    log.debug("Found offer {} in {}", offerId, client.getProviderName());
                    cacheService.cacheOffer(offer.get());
                    return offer;
                }
            }
        }

        log.debug("Offer {} not found", offerId);
        return Optional.empty();
    }

    /**
     * Retrieves airport information by IATA code.
     */
    public Optional<Airport> getAirport(String iataCode) {
        // Check cache first
        Optional<Airport> cached = cacheService.getCachedAirport(iataCode);
        if (cached.isPresent()) {
            return cached;
        }

        // Try each client
        for (GdsClient client : gdsClients) {
            if (client.isHealthy()) {
                Optional<Airport> airport = client.getAirport(iataCode);
                if (airport.isPresent()) {
                    cacheService.cacheAirport(airport.get());
                    return airport;
                }
            }
        }

        return Optional.empty();
    }

    /**
     * Retrieves all supported airports.
     */
    public List<Airport> getAllAirports() {
        // Check cache first
        Optional<List<Airport>> cached = cacheService.getCachedAirports();
        if (cached.isPresent() && !cached.get().isEmpty()) {
            return cached.get();
        }

        // Get from first healthy client
        for (GdsClient client : gdsClients) {
            if (client.isHealthy()) {
                List<Airport> airports = client.getAllAirports();
                if (!airports.isEmpty()) {
                    cacheService.cacheAirports(airports);
                    return airports;
                }
            }
        }

        return List.of();
    }

    /**
     * Retrieves all supported airlines.
     */
    public List<FlightSearchResponse.AirlineInfo> getAllAirlines() {
        // Check cache first
        Optional<List<FlightSearchResponse.AirlineInfo>> cached =
                cacheService.getCachedAirlines();
        if (cached.isPresent() && !cached.get().isEmpty()) {
            return cached.get();
        }

        // Get from first healthy client
        for (GdsClient client : gdsClients) {
            if (client.isHealthy()) {
                List<FlightSearchResponse.AirlineInfo> airlines = client.getAllAirlines();
                if (!airlines.isEmpty()) {
                    cacheService.cacheAirlines(airlines);
                    return airlines;
                }
            }
        }

        return List.of();
    }

    /**
     * Gets the primary (highest priority) healthy GDS provider name.
     */
    public String getPrimaryProvider() {
        return gdsClients.stream()
                .filter(GdsClient::isHealthy)
                .findFirst()
                .map(GdsClient::getProviderName)
                .orElse("NONE");
    }

    /**
     * Checks if any GDS client is healthy.
     */
    public boolean isAnyClientHealthy() {
        return gdsClients.stream().anyMatch(GdsClient::isHealthy);
    }

    /**
     * Gets health status of all GDS clients.
     */
    public List<GdsClientHealth> getClientsHealth() {
        return gdsClients.stream()
                .map(client -> new GdsClientHealth(
                        client.getProviderName(),
                        client.isHealthy(),
                        client.getPriority()))
                .toList();
    }

    /**
     * Health status record for a GDS client.
     */
    public record GdsClientHealth(String provider, boolean healthy, int priority) {}
}
