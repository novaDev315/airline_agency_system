package com.airline.gateway.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

/**
 * Rate limiting configuration properties.
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "gateway.rate-limit")
public class RateLimitConfig {

    /**
     * Enable or disable rate limiting globally.
     */
    private boolean enabled = true;

    /**
     * Default rate limit (requests per minute).
     */
    private int defaultLimit = 100;

    /**
     * Default time window in seconds.
     */
    private int defaultWindowSeconds = 60;

    /**
     * Rate limit for authenticated users.
     */
    private int authenticatedLimit = 200;

    /**
     * Rate limit for anonymous users.
     */
    private int anonymousLimit = 50;

    /**
     * Endpoint-specific rate limits.
     */
    private Map<String, EndpointRateLimit> endpoints = new HashMap<>();

    /**
     * IP-based rate limit configuration.
     */
    private IpRateLimit ipRateLimit = new IpRateLimit();

    /**
     * Rate limit response configuration.
     */
    private RateLimitResponse response = new RateLimitResponse();

    /**
     * Endpoint-specific rate limit configuration.
     */
    @Data
    public static class EndpointRateLimit {
        private String path;
        private int limit;
        private int windowSeconds = 60;
    }

    /**
     * IP-based rate limit configuration.
     */
    @Data
    public static class IpRateLimit {
        private boolean enabled = true;
        private int limit = 1000;
        private int windowSeconds = 60;
    }

    /**
     * Rate limit response configuration.
     */
    @Data
    public static class RateLimitResponse {
        private boolean includeHeaders = true;
        private String limitHeader = "X-RateLimit-Limit";
        private String remainingHeader = "X-RateLimit-Remaining";
        private String resetHeader = "X-RateLimit-Reset";
    }

    /**
     * Gets the rate limit for a specific endpoint or returns the default.
     *
     * @param path the endpoint path
     * @return the rate limit
     */
    public int getLimitForEndpoint(String path) {
        return endpoints.entrySet().stream()
                .filter(entry -> path.matches(entry.getValue().getPath().replace("**", ".*")))
                .findFirst()
                .map(entry -> entry.getValue().getLimit())
                .orElse(defaultLimit);
    }
}
