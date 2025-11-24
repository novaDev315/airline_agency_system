package com.airline.flightsearch.service;

import com.airline.flightsearch.dto.*;
import com.airline.flightsearch.exception.FlightNotFoundException;
import com.airline.flightsearch.exception.GdsServiceException;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

/**
 * Main flight search service that orchestrates GDS queries and caching.
 * Provides the primary API for flight search operations.
 */
@Slf4j
@Service
public class FlightSearchService {

    private static final long SEARCH_TIMEOUT_SECONDS = 10;

    private final GdsClientService gdsClientService;
    private final CacheService cacheService;
    private final Timer searchTimer;
    private final Counter searchCounter;
    private final Counter cacheHitCounter;
    private final Counter cacheMissCounter;

    public FlightSearchService(
            GdsClientService gdsClientService,
            CacheService cacheService,
            MeterRegistry meterRegistry) {
        this.gdsClientService = gdsClientService;
        this.cacheService = cacheService;

        // Initialize metrics
        this.searchTimer = Timer.builder("flight.search.duration")
                .description("Time taken to search flights")
                .register(meterRegistry);

        this.searchCounter = Counter.builder("flight.search.total")
                .description("Total number of flight searches")
                .register(meterRegistry);

        this.cacheHitCounter = Counter.builder("flight.search.cache.hit")
                .description("Number of cache hits")
                .register(meterRegistry);

        this.cacheMissCounter = Counter.builder("flight.search.cache.miss")
                .description("Number of cache misses")
                .register(meterRegistry);
    }

    /**
     * Searches for flights based on the given criteria.
     * First checks cache, then queries GDS if needed.
     *
     * @param request Search parameters
     * @return Search response with matching flight offers
     */
    public FlightSearchResponse searchFlights(FlightSearchRequest request) {
        searchCounter.increment();
        String searchId = generateSearchId();
        long startTime = System.currentTimeMillis();

        log.info("Flight search started: searchId={}, route={}->{}, date={}",
                searchId,
                request.getOriginLocationCode(),
                request.getDestinationLocationCode(),
                request.getDepartureDate());

        return searchTimer.record(() -> {
            try {
                // Check cache first
                Optional<FlightSearchResponse> cached = cacheService.getCachedSearchResults(request);
                if (cached.isPresent()) {
                    cacheHitCounter.increment();
                    log.info("Cache hit for search: searchId={}", searchId);
                    return enrichCachedResponse(cached.get(), searchId, true);
                }

                cacheMissCounter.increment();
                log.debug("Cache miss for search: searchId={}", searchId);

                // Query GDS
                List<FlightOffer> offers = executeSearch(request);
                long processingTime = System.currentTimeMillis() - startTime;

                // Build response
                FlightSearchResponse response = buildResponse(
                        request, offers, searchId, processingTime, false);

                // Cache results
                cacheService.cacheSearchResults(request, response);

                log.info("Flight search completed: searchId={}, offers={}, time={}ms",
                        searchId, offers.size(), processingTime);

                return response;

            } catch (GdsServiceException e) {
                log.error("GDS error during search: searchId={}, error={}",
                        searchId, e.getMessage());
                throw e;
            } catch (Exception e) {
                log.error("Unexpected error during search: searchId={}", searchId, e);
                throw new GdsServiceException("Search failed: " + e.getMessage(),
                        "INTERNAL", e);
            }
        });
    }

    /**
     * Retrieves a specific flight offer by ID.
     *
     * @param offerId The flight offer ID
     * @return The flight offer
     * @throws FlightNotFoundException if offer not found
     */
    public FlightOffer getFlightOffer(String offerId) {
        log.debug("Retrieving flight offer: {}", offerId);

        return gdsClientService.getFlightOffer(offerId)
                .or(() -> cacheService.getCachedOffer(offerId))
                .orElseThrow(() -> new FlightNotFoundException(offerId));
    }

    /**
     * Retrieves list of all supported airports.
     *
     * @return List of airports
     */
    public List<Airport> getAirports() {
        log.debug("Retrieving airport list");

        List<Airport> airports = gdsClientService.getAllAirports();

        if (airports.isEmpty()) {
            log.warn("No airports available from GDS, checking cache");
            return cacheService.getCachedAirports().orElse(List.of());
        }

        return airports;
    }

    /**
     * Retrieves list of all supported airlines.
     *
     * @return List of airlines
     */
    public List<FlightSearchResponse.AirlineInfo> getAirlines() {
        log.debug("Retrieving airline list");

        List<FlightSearchResponse.AirlineInfo> airlines = gdsClientService.getAllAirlines();

        if (airlines.isEmpty()) {
            log.warn("No airlines available from GDS, checking cache");
            return cacheService.getCachedAirlines().orElse(List.of());
        }

        return airlines;
    }

    /**
     * Gets airport by IATA code.
     */
    public Optional<Airport> getAirport(String iataCode) {
        return gdsClientService.getAirport(iataCode);
    }

    /**
     * Executes the search against GDS with timeout handling.
     */
    private List<FlightOffer> executeSearch(FlightSearchRequest request) {
        try {
            CompletableFuture<List<FlightOffer>> future =
                    gdsClientService.searchFlights(request);

            return future.get(SEARCH_TIMEOUT_SECONDS, TimeUnit.SECONDS);

        } catch (TimeoutException e) {
            log.error("Search timed out after {}s", SEARCH_TIMEOUT_SECONDS);
            throw GdsServiceException.timeout(gdsClientService.getPrimaryProvider());

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new GdsServiceException("Search interrupted",
                    gdsClientService.getPrimaryProvider(), e);

        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof GdsServiceException gdsEx) {
                throw gdsEx;
            }
            throw new GdsServiceException("Search execution failed: " + cause.getMessage(),
                    gdsClientService.getPrimaryProvider(), cause);
        }
    }

    /**
     * Builds the search response with metadata.
     */
    private FlightSearchResponse buildResponse(
            FlightSearchRequest request,
            List<FlightOffer> offers,
            String searchId,
            long processingTimeMs,
            boolean fromCache) {

        // Sort offers by price
        List<FlightOffer> sortedOffers = offers.stream()
                .sorted(Comparator.comparing(o -> o.getPrice().getTotal()))
                .limit(request.getMaxResults())
                .toList();

        // Build dictionaries
        FlightSearchResponse.DictionaryData dictionaries = buildDictionaries(sortedOffers);

        // Build request summary
        FlightSearchResponse.SearchRequestSummary requestSummary =
                FlightSearchResponse.SearchRequestSummary.builder()
                        .origin(request.getOriginLocationCode())
                        .destination(request.getDestinationLocationCode())
                        .departureDate(request.getDepartureDate().toString())
                        .returnDate(request.getReturnDate() != null ?
                                request.getReturnDate().toString() : null)
                        .passengers(request.getTotalPassengers())
                        .travelClass(request.getTravelClass())
                        .nonStop(request.isNonStop())
                        .build();

        // Build metadata
        FlightSearchResponse.SearchMetadata metadata =
                FlightSearchResponse.SearchMetadata.builder()
                        .searchId(searchId)
                        .source(gdsClientService.getPrimaryProvider())
                        .fromCache(fromCache)
                        .processingTimeMs(processingTimeMs)
                        .searchTimestamp(LocalDateTime.now())
                        .currency(request.getCurrencyCode())
                        .request(requestSummary)
                        .warnings(buildWarnings(sortedOffers, request))
                        .build();

        return FlightSearchResponse.builder()
                .offers(sortedOffers)
                .totalOffers(sortedOffers.size())
                .metadata(metadata)
                .dictionaries(dictionaries)
                .build();
    }

    /**
     * Builds dictionary data from offers.
     */
    private FlightSearchResponse.DictionaryData buildDictionaries(List<FlightOffer> offers) {
        Map<String, Airport> airports = new HashMap<>();
        Map<String, FlightSearchResponse.AirlineInfo> airlines = new HashMap<>();
        Map<String, FlightSearchResponse.AircraftInfo> aircraft = new HashMap<>();

        for (FlightOffer offer : offers) {
            if (offer.getSegments() != null) {
                for (FlightSegment segment : offer.getSegments()) {
                    // Airports
                    if (segment.getDeparture() != null) {
                        airports.putIfAbsent(segment.getDeparture().getIataCode(),
                                segment.getDeparture());
                    }
                    if (segment.getArrival() != null) {
                        airports.putIfAbsent(segment.getArrival().getIataCode(),
                                segment.getArrival());
                    }

                    // Airlines
                    if (segment.getCarrierCode() != null) {
                        airlines.putIfAbsent(segment.getCarrierCode(),
                                FlightSearchResponse.AirlineInfo.builder()
                                        .code(segment.getCarrierCode())
                                        .name(segment.getCarrierName())
                                        .build());
                    }

                    // Aircraft
                    if (segment.getAircraftCode() != null) {
                        aircraft.putIfAbsent(segment.getAircraftCode(),
                                FlightSearchResponse.AircraftInfo.builder()
                                        .code(segment.getAircraftCode())
                                        .name(segment.getAircraftDescription())
                                        .build());
                    }
                }
            }
        }

        return FlightSearchResponse.DictionaryData.builder()
                .airports(airports)
                .airlines(airlines)
                .aircraft(aircraft)
                .build();
    }

    /**
     * Builds warning messages for the response.
     */
    private List<String> buildWarnings(List<FlightOffer> offers, FlightSearchRequest request) {
        List<String> warnings = new ArrayList<>();

        if (offers.isEmpty()) {
            warnings.add("No flights found matching your criteria. " +
                    "Try adjusting your dates or selecting different airports.");
        }

        if (request.isNonStop() && offers.stream().anyMatch(o -> o.getNumberOfStops() > 0)) {
            warnings.add("Some results include connecting flights as " +
                    "no non-stop options are available.");
        }

        if (offers.stream().anyMatch(FlightOffer::isInstantTicketingRequired)) {
            warnings.add("Some fares require instant ticketing and " +
                    "may not be held for later purchase.");
        }

        return warnings;
    }

    /**
     * Enriches a cached response with current metadata.
     */
    private FlightSearchResponse enrichCachedResponse(
            FlightSearchResponse cached, String searchId, boolean fromCache) {

        FlightSearchResponse.SearchMetadata updatedMetadata =
                FlightSearchResponse.SearchMetadata.builder()
                        .searchId(searchId)
                        .source(cached.getMetadata().getSource())
                        .fromCache(fromCache)
                        .processingTimeMs(0)
                        .searchTimestamp(LocalDateTime.now())
                        .currency(cached.getMetadata().getCurrency())
                        .request(cached.getMetadata().getRequest())
                        .warnings(cached.getMetadata().getWarnings())
                        .build();

        return FlightSearchResponse.builder()
                .offers(cached.getOffers())
                .totalOffers(cached.getTotalOffers())
                .metadata(updatedMetadata)
                .dictionaries(cached.getDictionaries())
                .build();
    }

    /**
     * Generates a unique search ID for tracking.
     */
    private String generateSearchId() {
        return "srch-" + UUID.randomUUID().toString().substring(0, 12);
    }
}
