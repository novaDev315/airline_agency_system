package com.airline.flightsearch.service;

import com.airline.flightsearch.config.RedisConfig;
import com.airline.flightsearch.dto.Airport;
import com.airline.flightsearch.dto.FlightOffer;
import com.airline.flightsearch.dto.FlightSearchRequest;
import com.airline.flightsearch.dto.FlightSearchResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Service for caching flight search results and reference data in Redis.
 * Provides fallback data when GDS services are unavailable.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CacheService {

    private final RedisTemplate<String, Object> redisTemplate;

    private static final String SEARCH_PREFIX = "flight:search:";
    private static final String OFFER_PREFIX = "flight:offer:";
    private static final String AIRPORT_PREFIX = "flight:airport:";
    private static final String AIRLINE_PREFIX = "flight:airline:";
    private static final String AIRPORTS_LIST_KEY = "flight:airports:all";
    private static final String AIRLINES_LIST_KEY = "flight:airlines:all";

    private static final Duration SEARCH_TTL = Duration.ofHours(4);
    private static final Duration OFFER_TTL = Duration.ofHours(1);
    private static final Duration AIRPORT_TTL = Duration.ofHours(24);
    private static final Duration AIRLINE_TTL = Duration.ofHours(24);

    // ==================== Search Results Caching ====================

    /**
     * Caches search results.
     *
     * @param request  The search request used as cache key
     * @param response The search response to cache
     */
    public void cacheSearchResults(FlightSearchRequest request, FlightSearchResponse response) {
        try {
            String key = SEARCH_PREFIX + request.toCacheKey();
            redisTemplate.opsForValue().set(key, response, SEARCH_TTL);
            log.debug("Cached search results: key={}, offers={}", key, response.getTotalOffers());

            // Also cache individual offers for direct retrieval
            if (response.getOffers() != null) {
                for (FlightOffer offer : response.getOffers()) {
                    cacheOffer(offer);
                }
            }
        } catch (Exception e) {
            log.warn("Failed to cache search results: {}", e.getMessage());
        }
    }

    /**
     * Retrieves cached search results.
     *
     * @param request The search request
     * @return Optional containing cached response if available
     */
    public Optional<FlightSearchResponse> getCachedSearchResults(FlightSearchRequest request) {
        try {
            String key = SEARCH_PREFIX + request.toCacheKey();
            Object cached = redisTemplate.opsForValue().get(key);
            if (cached instanceof FlightSearchResponse response) {
                log.debug("Cache hit for search: key={}", key);
                return Optional.of(response);
            }
        } catch (Exception e) {
            log.warn("Failed to retrieve cached search results: {}", e.getMessage());
        }
        return Optional.empty();
    }

    /**
     * Checks if search results are cached.
     */
    public boolean hasSearchResults(FlightSearchRequest request) {
        try {
            String key = SEARCH_PREFIX + request.toCacheKey();
            return Boolean.TRUE.equals(redisTemplate.hasKey(key));
        } catch (Exception e) {
            log.warn("Failed to check cache: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Gets the TTL of cached search results.
     */
    public Optional<Long> getSearchResultsTtl(FlightSearchRequest request) {
        try {
            String key = SEARCH_PREFIX + request.toCacheKey();
            Long ttl = redisTemplate.getExpire(key, TimeUnit.SECONDS);
            return ttl != null && ttl > 0 ? Optional.of(ttl) : Optional.empty();
        } catch (Exception e) {
            log.warn("Failed to get TTL: {}", e.getMessage());
            return Optional.empty();
        }
    }

    // ==================== Individual Offer Caching ====================

    /**
     * Caches a single flight offer.
     */
    public void cacheOffer(FlightOffer offer) {
        try {
            String key = OFFER_PREFIX + offer.getId();
            redisTemplate.opsForValue().set(key, offer, OFFER_TTL);
            log.trace("Cached offer: {}", offer.getId());
        } catch (Exception e) {
            log.warn("Failed to cache offer {}: {}", offer.getId(), e.getMessage());
        }
    }

    /**
     * Retrieves a cached flight offer.
     */
    public Optional<FlightOffer> getCachedOffer(String offerId) {
        try {
            String key = OFFER_PREFIX + offerId;
            Object cached = redisTemplate.opsForValue().get(key);
            if (cached instanceof FlightOffer offer) {
                log.debug("Cache hit for offer: {}", offerId);
                return Optional.of(offer);
            }
        } catch (Exception e) {
            log.warn("Failed to retrieve cached offer {}: {}", offerId, e.getMessage());
        }
        return Optional.empty();
    }

    // ==================== Airport Data Caching ====================

    /**
     * Caches airport data.
     */
    public void cacheAirport(Airport airport) {
        try {
            String key = AIRPORT_PREFIX + airport.getIataCode();
            redisTemplate.opsForValue().set(key, airport, AIRPORT_TTL);
            log.trace("Cached airport: {}", airport.getIataCode());
        } catch (Exception e) {
            log.warn("Failed to cache airport {}: {}", airport.getIataCode(), e.getMessage());
        }
    }

    /**
     * Caches multiple airports.
     */
    public void cacheAirports(List<Airport> airports) {
        try {
            Map<String, Airport> airportMap = airports.stream()
                    .collect(Collectors.toMap(
                            a -> AIRPORT_PREFIX + a.getIataCode(),
                            a -> a
                    ));
            redisTemplate.opsForValue().multiSet(airportMap);

            // Also cache the list of all airports
            redisTemplate.opsForValue().set(AIRPORTS_LIST_KEY, airports, AIRPORT_TTL);
            log.debug("Cached {} airports", airports.size());
        } catch (Exception e) {
            log.warn("Failed to cache airports: {}", e.getMessage());
        }
    }

    /**
     * Retrieves a cached airport.
     */
    public Optional<Airport> getCachedAirport(String iataCode) {
        try {
            String key = AIRPORT_PREFIX + iataCode;
            Object cached = redisTemplate.opsForValue().get(key);
            if (cached instanceof Airport airport) {
                return Optional.of(airport);
            }
        } catch (Exception e) {
            log.warn("Failed to retrieve cached airport {}: {}", iataCode, e.getMessage());
        }
        return Optional.empty();
    }

    /**
     * Retrieves all cached airports.
     */
    @SuppressWarnings("unchecked")
    public Optional<List<Airport>> getCachedAirports() {
        try {
            Object cached = redisTemplate.opsForValue().get(AIRPORTS_LIST_KEY);
            if (cached instanceof List) {
                return Optional.of((List<Airport>) cached);
            }
        } catch (Exception e) {
            log.warn("Failed to retrieve cached airports: {}", e.getMessage());
        }
        return Optional.empty();
    }

    // ==================== Airline Data Caching ====================

    /**
     * Caches airline data.
     */
    public void cacheAirlines(List<FlightSearchResponse.AirlineInfo> airlines) {
        try {
            redisTemplate.opsForValue().set(AIRLINES_LIST_KEY, airlines, AIRLINE_TTL);
            log.debug("Cached {} airlines", airlines.size());
        } catch (Exception e) {
            log.warn("Failed to cache airlines: {}", e.getMessage());
        }
    }

    /**
     * Retrieves all cached airlines.
     */
    @SuppressWarnings("unchecked")
    public Optional<List<FlightSearchResponse.AirlineInfo>> getCachedAirlines() {
        try {
            Object cached = redisTemplate.opsForValue().get(AIRLINES_LIST_KEY);
            if (cached instanceof List) {
                return Optional.of((List<FlightSearchResponse.AirlineInfo>) cached);
            }
        } catch (Exception e) {
            log.warn("Failed to retrieve cached airlines: {}", e.getMessage());
        }
        return Optional.empty();
    }

    // ==================== Cache Management ====================

    /**
     * Clears all flight search caches.
     */
    public void clearSearchCache() {
        try {
            Set<String> keys = redisTemplate.keys(SEARCH_PREFIX + "*");
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
                log.info("Cleared {} search cache entries", keys.size());
            }
        } catch (Exception e) {
            log.warn("Failed to clear search cache: {}", e.getMessage());
        }
    }

    /**
     * Clears all offer caches.
     */
    public void clearOfferCache() {
        try {
            Set<String> keys = redisTemplate.keys(OFFER_PREFIX + "*");
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
                log.info("Cleared {} offer cache entries", keys.size());
            }
        } catch (Exception e) {
            log.warn("Failed to clear offer cache: {}", e.getMessage());
        }
    }

    /**
     * Gets cache statistics.
     */
    public CacheStats getCacheStats() {
        try {
            Set<String> searchKeys = redisTemplate.keys(SEARCH_PREFIX + "*");
            Set<String> offerKeys = redisTemplate.keys(OFFER_PREFIX + "*");
            Set<String> airportKeys = redisTemplate.keys(AIRPORT_PREFIX + "*");

            return new CacheStats(
                    searchKeys != null ? searchKeys.size() : 0,
                    offerKeys != null ? offerKeys.size() : 0,
                    airportKeys != null ? airportKeys.size() : 0
            );
        } catch (Exception e) {
            log.warn("Failed to get cache stats: {}", e.getMessage());
            return new CacheStats(0, 0, 0);
        }
    }

    /**
     * Cache statistics record.
     */
    public record CacheStats(int searchEntries, int offerEntries, int airportEntries) {
        public int getTotalEntries() {
            return searchEntries + offerEntries + airportEntries;
        }
    }
}
