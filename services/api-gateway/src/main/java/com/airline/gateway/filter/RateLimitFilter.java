package com.airline.gateway.filter;

import com.airline.common.dto.ErrorResponse;
import com.airline.gateway.config.RateLimitConfig;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;

/**
 * Rate limiting filter to prevent API abuse.
 * <p>
 * Uses Redis for distributed rate limiting across gateway instances.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RateLimitFilter implements GlobalFilter {

    private static final String RATE_LIMIT_PREFIX = "rate_limit:";
    private static final String USER_ID_HEADER = "X-User-ID";

    private final ReactiveRedisTemplate<String, String> redisTemplate;
    private final RateLimitConfig rateLimitConfig;
    private final ObjectMapper objectMapper;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (!rateLimitConfig.isEnabled()) {
            return chain.filter(exchange);
        }

        ServerHttpRequest request = exchange.getRequest();
        String path = request.getPath().value();
        String clientId = getClientIdentifier(exchange);
        int limit = getRateLimitForRequest(exchange);

        String key = RATE_LIMIT_PREFIX + clientId + ":" + normalizePathForRateLimit(path);

        return redisTemplate.opsForValue().increment(key)
                .flatMap(currentCount -> {
                    if (currentCount == 1) {
                        // First request, set expiration
                        return redisTemplate.expire(key, Duration.ofSeconds(rateLimitConfig.getDefaultWindowSeconds()))
                                .thenReturn(currentCount);
                    }
                    return Mono.just(currentCount);
                })
                .flatMap(currentCount -> {
                    if (currentCount > limit) {
                        log.warn("Rate limit exceeded for client {} on path {}: {} > {}",
                                clientId, path, currentCount, limit);
                        return onRateLimitExceeded(exchange, limit, currentCount.intValue());
                    }

                    // Add rate limit headers to response
                    if (rateLimitConfig.getResponse().isIncludeHeaders()) {
                        addRateLimitHeaders(exchange, limit, limit - currentCount.intValue());
                    }

                    return chain.filter(exchange);
                })
                .onErrorResume(e -> {
                    // If Redis is unavailable, allow the request but log warning
                    log.warn("Rate limiting unavailable (Redis error), allowing request: {}", e.getMessage());
                    return chain.filter(exchange);
                });
    }

    /**
     * Gets the client identifier for rate limiting.
     * Uses user ID if authenticated, otherwise IP address.
     */
    private String getClientIdentifier(ServerWebExchange exchange) {
        ServerHttpRequest request = exchange.getRequest();

        // Check for authenticated user
        String userId = request.getHeaders().getFirst(USER_ID_HEADER);
        if (userId != null && !userId.isEmpty()) {
            return "user:" + userId;
        }

        // Fall back to IP address
        String clientIp = extractClientIp(request);
        return "ip:" + clientIp;
    }

    /**
     * Extracts the client IP address from the request.
     */
    private String extractClientIp(ServerHttpRequest request) {
        // Check X-Forwarded-For header first (for proxied requests)
        String xForwardedFor = request.getHeaders().getFirst("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }

        // Check X-Real-IP header
        String xRealIp = request.getHeaders().getFirst("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty()) {
            return xRealIp;
        }

        // Fall back to remote address
        if (request.getRemoteAddress() != null) {
            return request.getRemoteAddress().getAddress().getHostAddress();
        }

        return "unknown";
    }

    /**
     * Gets the rate limit for the current request.
     */
    private int getRateLimitForRequest(ServerWebExchange exchange) {
        String path = exchange.getRequest().getPath().value();

        // Check for endpoint-specific limit
        int endpointLimit = rateLimitConfig.getLimitForEndpoint(path);
        if (endpointLimit != rateLimitConfig.getDefaultLimit()) {
            return endpointLimit;
        }

        // Check if authenticated user
        String userId = exchange.getRequest().getHeaders().getFirst(USER_ID_HEADER);
        if (userId != null && !userId.isEmpty()) {
            return rateLimitConfig.getAuthenticatedLimit();
        }

        return rateLimitConfig.getAnonymousLimit();
    }

    /**
     * Normalizes the path for rate limiting (removes IDs, query params).
     */
    private String normalizePathForRateLimit(String path) {
        // Replace UUIDs and numeric IDs with placeholder
        return path.replaceAll("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}", "{id}")
                .replaceAll("/\\d+", "/{id}")
                .split("\\?")[0]; // Remove query parameters
    }

    /**
     * Adds rate limit headers to the response.
     */
    private void addRateLimitHeaders(ServerWebExchange exchange, int limit, int remaining) {
        RateLimitConfig.RateLimitResponse responseConfig = rateLimitConfig.getResponse();
        ServerHttpResponse response = exchange.getResponse();

        response.getHeaders().add(responseConfig.getLimitHeader(), String.valueOf(limit));
        response.getHeaders().add(responseConfig.getRemainingHeader(),
                String.valueOf(Math.max(0, remaining)));
        response.getHeaders().add(responseConfig.getResetHeader(),
                String.valueOf(System.currentTimeMillis() / 1000 + rateLimitConfig.getDefaultWindowSeconds()));
    }

    /**
     * Handles rate limit exceeded response.
     */
    private Mono<Void> onRateLimitExceeded(ServerWebExchange exchange, int limit, int currentCount) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        // Add rate limit headers
        RateLimitConfig.RateLimitResponse responseConfig = rateLimitConfig.getResponse();
        response.getHeaders().add(responseConfig.getLimitHeader(), String.valueOf(limit));
        response.getHeaders().add(responseConfig.getRemainingHeader(), "0");
        response.getHeaders().add(responseConfig.getResetHeader(),
                String.valueOf(System.currentTimeMillis() / 1000 + rateLimitConfig.getDefaultWindowSeconds()));
        response.getHeaders().add("Retry-After", String.valueOf(rateLimitConfig.getDefaultWindowSeconds()));

        ErrorResponse errorResponse = ErrorResponse.builder()
                .status(429)
                .title("Too Many Requests")
                .detail("Rate limit exceeded. Maximum " + limit + " requests per " +
                        rateLimitConfig.getDefaultWindowSeconds() + " seconds.")
                .timestamp(Instant.now())
                .path(exchange.getRequest().getPath().value())
                .build();

        try {
            String body = objectMapper.writeValueAsString(errorResponse);
            DataBuffer buffer = response.bufferFactory()
                    .wrap(body.getBytes(StandardCharsets.UTF_8));
            return response.writeWith(Mono.just(buffer));
        } catch (JsonProcessingException e) {
            log.error("Error serializing rate limit response", e);
            return response.setComplete();
        }
    }
}
