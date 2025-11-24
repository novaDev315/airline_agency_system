package com.airline.flightsearch.client;

import com.airline.flightsearch.config.AmadeusConfig;
import com.airline.flightsearch.dto.*;
import com.airline.flightsearch.exception.GdsServiceException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Amadeus GDS client implementation.
 * Handles OAuth2 authentication and flight search operations.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "amadeus.enabled", havingValue = "true", matchIfMissing = false)
public class AmadeusClient implements GdsClient {

    private static final String PROVIDER_NAME = "AMADEUS";

    private final WebClient webClient;
    private final AmadeusConfig config;
    private final AtomicReference<TokenInfo> tokenCache = new AtomicReference<>();
    private final Map<String, FlightOffer> offerCache = new ConcurrentHashMap<>();

    public AmadeusClient(WebClient amadeusWebClient, AmadeusConfig config) {
        this.webClient = amadeusWebClient;
        this.config = config;
    }

    @Override
    public String getProviderName() {
        return PROVIDER_NAME;
    }

    @Override
    public CompletableFuture<List<FlightOffer>> searchFlights(FlightSearchRequest request) {
        return getAccessToken()
                .flatMap(token -> executeSearch(request, token))
                .doOnSuccess(offers -> log.info("Amadeus search returned {} offers", offers.size()))
                .doOnError(error -> log.error("Amadeus search failed: {}", error.getMessage()))
                .toFuture();
    }

    @Override
    public Optional<FlightOffer> getFlightOffer(String offerId) {
        return Optional.ofNullable(offerCache.get(offerId));
    }

    @Override
    public Optional<Airport> getAirport(String iataCode) {
        // In production, this would call Amadeus Location API
        return Optional.empty();
    }

    @Override
    public List<Airport> getAllAirports() {
        // In production, this would call Amadeus Location API
        return List.of();
    }

    @Override
    public List<FlightSearchResponse.AirlineInfo> getAllAirlines() {
        // In production, this would call Amadeus Airline API
        return List.of();
    }

    @Override
    public boolean isHealthy() {
        try {
            return getAccessToken()
                    .map(token -> true)
                    .onErrorReturn(false)
                    .block(Duration.ofSeconds(5));
        } catch (Exception e) {
            log.warn("Amadeus health check failed: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public int getPriority() {
        return 0; // Highest priority
    }

    /**
     * Gets or refreshes the OAuth2 access token.
     */
    private Mono<String> getAccessToken() {
        TokenInfo cached = tokenCache.get();
        if (cached != null && !cached.isExpired()) {
            return Mono.just(cached.accessToken);
        }

        log.debug("Requesting new Amadeus access token");

        MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
        formData.add("grant_type", "client_credentials");
        formData.add("client_id", config.getApiKey());
        formData.add("client_secret", config.getApiSecret());

        return webClient.post()
                .uri(config.getTokenUrl())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(BodyInserters.fromFormData(formData))
                .retrieve()
                .onStatus(HttpStatusCode::isError, response ->
                        Mono.error(GdsServiceException.authenticationFailed(PROVIDER_NAME)))
                .bodyToMono(TokenResponse.class)
                .map(response -> {
                    TokenInfo newToken = new TokenInfo(
                            response.accessToken,
                            Instant.now().plusSeconds(response.expiresIn - 60)
                    );
                    tokenCache.set(newToken);
                    log.debug("Amadeus token refreshed, expires at {}", newToken.expiresAt);
                    return newToken.accessToken;
                });
    }

    /**
     * Executes the flight search request.
     */
    private Mono<List<FlightOffer>> executeSearch(FlightSearchRequest request, String token) {
        String url = buildSearchUrl(request);

        return webClient.get()
                .uri(url)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .onStatus(status -> status.value() == 429,
                        response -> Mono.error(GdsServiceException.rateLimited(PROVIDER_NAME)))
                .onStatus(status -> status.value() == 503,
                        response -> Mono.error(GdsServiceException.serviceUnavailable(PROVIDER_NAME)))
                .onStatus(HttpStatusCode::isError,
                        response -> response.bodyToMono(String.class)
                                .flatMap(body -> Mono.error(
                                        new GdsServiceException("Search failed: " + body, PROVIDER_NAME))))
                .bodyToMono(AmadeusSearchResponse.class)
                .map(this::mapToFlightOffers);
    }

    /**
     * Builds the search URL with query parameters.
     */
    private String buildSearchUrl(FlightSearchRequest request) {
        StringBuilder url = new StringBuilder(config.getFlightOffersUrl());
        url.append("?originLocationCode=").append(request.getOriginLocationCode());
        url.append("&destinationLocationCode=").append(request.getDestinationLocationCode());
        url.append("&departureDate=").append(request.getDepartureDate());
        url.append("&adults=").append(request.getAdults());

        if (request.getReturnDate() != null) {
            url.append("&returnDate=").append(request.getReturnDate());
        }
        if (request.getChildren() > 0) {
            url.append("&children=").append(request.getChildren());
        }
        if (request.getInfants() > 0) {
            url.append("&infants=").append(request.getInfants());
        }
        if (request.getTravelClass() != null) {
            url.append("&travelClass=").append(request.getTravelClass());
        }
        if (request.isNonStop()) {
            url.append("&nonStop=true");
        }
        url.append("&currencyCode=").append(request.getCurrencyCode());
        url.append("&max=").append(request.getMaxResults());

        return url.toString();
    }

    /**
     * Maps Amadeus response to internal flight offers.
     */
    private List<FlightOffer> mapToFlightOffers(AmadeusSearchResponse response) {
        if (response == null || response.data == null) {
            return List.of();
        }

        List<FlightOffer> offers = new ArrayList<>();
        for (AmadeusFlightOffer amadeusOffer : response.data) {
            FlightOffer offer = mapSingleOffer(amadeusOffer, response.dictionaries);
            offers.add(offer);
            offerCache.put(offer.getId(), offer);
        }
        return offers;
    }

    /**
     * Maps a single Amadeus offer to internal format.
     */
    private FlightOffer mapSingleOffer(AmadeusFlightOffer amadeusOffer,
                                       Map<String, Object> dictionaries) {
        List<FlightSegment> segments = new ArrayList<>();

        if (amadeusOffer.itineraries != null) {
            for (AmadeusItinerary itinerary : amadeusOffer.itineraries) {
                if (itinerary.segments != null) {
                    for (AmadeusSegment seg : itinerary.segments) {
                        segments.add(mapSegment(seg, dictionaries));
                    }
                }
            }
        }

        Price price = mapPrice(amadeusOffer.price);

        return FlightOffer.builder()
                .id(amadeusOffer.id)
                .source(PROVIDER_NAME)
                .instantTicketingRequired(amadeusOffer.instantTicketingRequired)
                .segments(segments)
                .outboundSegments(segments)
                .price(price)
                .numberOfStops(calculateStops(amadeusOffer))
                .totalDuration(parseDuration(amadeusOffer))
                .lastTicketingDate(parseDateTime(amadeusOffer.lastTicketingDate))
                .availableSeats(amadeusOffer.numberOfBookableSeats)
                .validatingAirlineCode(amadeusOffer.validatingAirlineCodes != null &&
                        !amadeusOffer.validatingAirlineCodes.isEmpty() ?
                        amadeusOffer.validatingAirlineCodes.get(0) : null)
                .build();
    }

    private FlightSegment mapSegment(AmadeusSegment seg, Map<String, Object> dictionaries) {
        return FlightSegment.builder()
                .id(seg.id)
                .carrierCode(seg.carrierCode)
                .flightNumber(seg.number)
                .aircraftCode(seg.aircraft != null ? seg.aircraft.code : null)
                .departure(Airport.builder()
                        .iataCode(seg.departure.iataCode)
                        .terminal(seg.departure.terminal)
                        .build())
                .arrival(Airport.builder()
                        .iataCode(seg.arrival.iataCode)
                        .terminal(seg.arrival.terminal)
                        .build())
                .departureTime(parseDateTime(seg.departure.at))
                .arrivalTime(parseDateTime(seg.arrival.at))
                .duration(seg.duration != null ? Duration.parse(seg.duration) : null)
                .numberOfStops(seg.numberOfStops)
                .build();
    }

    private Price mapPrice(AmadeusPrice amadeusPrice) {
        if (amadeusPrice == null) {
            return null;
        }
        return Price.builder()
                .total(new BigDecimal(amadeusPrice.total))
                .base(amadeusPrice.base != null ? new BigDecimal(amadeusPrice.base) : null)
                .currency(amadeusPrice.currency)
                .grandTotal(amadeusPrice.grandTotal != null ?
                        new BigDecimal(amadeusPrice.grandTotal) : null)
                .build();
    }

    private int calculateStops(AmadeusFlightOffer offer) {
        if (offer.itineraries == null || offer.itineraries.isEmpty()) {
            return 0;
        }
        AmadeusItinerary first = offer.itineraries.get(0);
        return first.segments != null ? first.segments.size() - 1 : 0;
    }

    private Duration parseDuration(AmadeusFlightOffer offer) {
        if (offer.itineraries == null || offer.itineraries.isEmpty()) {
            return null;
        }
        String duration = offer.itineraries.get(0).duration;
        return duration != null ? Duration.parse(duration) : null;
    }

    private LocalDateTime parseDateTime(String dateTimeStr) {
        if (dateTimeStr == null) {
            return null;
        }
        try {
            return LocalDateTime.parse(dateTimeStr.replace("Z", ""));
        } catch (Exception e) {
            return null;
        }
    }

    // Internal DTOs for Amadeus response mapping

    private record TokenInfo(String accessToken, Instant expiresAt) {
        boolean isExpired() {
            return Instant.now().isAfter(expiresAt);
        }
    }

    private static class TokenResponse {
        public String accessToken;
        public int expiresIn;
    }

    private static class AmadeusSearchResponse {
        public List<AmadeusFlightOffer> data;
        public Map<String, Object> dictionaries;
    }

    private static class AmadeusFlightOffer {
        public String id;
        public boolean instantTicketingRequired;
        public List<String> validatingAirlineCodes;
        public int numberOfBookableSeats;
        public String lastTicketingDate;
        public List<AmadeusItinerary> itineraries;
        public AmadeusPrice price;
    }

    private static class AmadeusItinerary {
        public String duration;
        public List<AmadeusSegment> segments;
    }

    private static class AmadeusSegment {
        public String id;
        public String carrierCode;
        public String number;
        public AmadeusLocation departure;
        public AmadeusLocation arrival;
        public AmadeusAircraft aircraft;
        public String duration;
        public int numberOfStops;
    }

    private static class AmadeusLocation {
        public String iataCode;
        public String terminal;
        public String at;
    }

    private static class AmadeusAircraft {
        public String code;
    }

    private static class AmadeusPrice {
        public String currency;
        public String total;
        public String base;
        public String grandTotal;
    }
}
