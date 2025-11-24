package com.airline.gateway.config;

import com.airline.gateway.filter.AuthenticationFilter;
import com.airline.gateway.filter.LoggingFilter;
import com.airline.gateway.filter.RateLimitFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

/**
 * Gateway configuration for route definitions and global filters.
 */
@Configuration
@RequiredArgsConstructor
public class GatewayConfig {

    private final AuthenticationFilter authenticationFilter;
    private final RateLimitFilter rateLimitFilter;
    private final LoggingFilter loggingFilter;

    /**
     * Programmatic route configuration.
     * <p>
     * Routes are also defined in application.yml for easier maintenance.
     * This method provides additional programmatic customization.
     */
    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                // User Service routes
                .route("user-service", r -> r
                        .path("/api/v1/users/**", "/api/v1/auth/**")
                        .filters(f -> f
                                .circuitBreaker(c -> c
                                        .setName("userServiceCircuitBreaker")
                                        .setFallbackUri("forward:/fallback/user-service"))
                                .retry(retryConfig -> retryConfig
                                        .setRetries(3)
                                        .setBackoff(java.time.Duration.ofMillis(100),
                                                java.time.Duration.ofMillis(1000),
                                                2, true)))
                        .uri("lb://user-service"))

                // Flight Search Service routes
                .route("flight-search-service", r -> r
                        .path("/api/v1/flights/**")
                        .filters(f -> f
                                .circuitBreaker(c -> c
                                        .setName("flightSearchCircuitBreaker")
                                        .setFallbackUri("forward:/fallback/flight-search"))
                                .retry(retryConfig -> retryConfig
                                        .setRetries(2)))
                        .uri("lb://flight-search-service"))

                // Booking Service routes
                .route("booking-service", r -> r
                        .path("/api/v1/bookings/**")
                        .filters(f -> f
                                .circuitBreaker(c -> c
                                        .setName("bookingServiceCircuitBreaker")
                                        .setFallbackUri("forward:/fallback/booking-service")))
                        .uri("lb://booking-service"))

                // Payment Service routes
                .route("payment-service", r -> r
                        .path("/api/v1/payments/**")
                        .filters(f -> f
                                .circuitBreaker(c -> c
                                        .setName("paymentServiceCircuitBreaker")
                                        .setFallbackUri("forward:/fallback/payment-service")))
                        .uri("lb://payment-service"))

                // Notification Service routes
                .route("notification-service", r -> r
                        .path("/api/v1/notifications/**")
                        .filters(f -> f
                                .circuitBreaker(c -> c
                                        .setName("notificationServiceCircuitBreaker")
                                        .setFallbackUri("forward:/fallback/notification-service")))
                        .uri("lb://notification-service"))

                .build();
    }

    /**
     * Global logging filter with highest precedence.
     */
    @Bean
    public GlobalFilter globalLoggingFilter() {
        return (exchange, chain) -> loggingFilter.filter(exchange, chain);
    }

    /**
     * Authentication filter order (runs before rate limiting).
     */
    @Bean
    public GlobalFilter orderedAuthenticationFilter() {
        return new OrderedGlobalFilter(authenticationFilter, Ordered.HIGHEST_PRECEDENCE + 100);
    }

    /**
     * Rate limit filter order (runs after authentication).
     */
    @Bean
    public GlobalFilter orderedRateLimitFilter() {
        return new OrderedGlobalFilter(rateLimitFilter, Ordered.HIGHEST_PRECEDENCE + 200);
    }

    /**
     * Wrapper class to provide ordering for global filters.
     */
    @RequiredArgsConstructor
    private static class OrderedGlobalFilter implements GlobalFilter, Ordered {
        private final GlobalFilter delegate;
        private final int order;

        @Override
        public reactor.core.publisher.Mono<Void> filter(
                org.springframework.web.server.ServerWebExchange exchange,
                org.springframework.cloud.gateway.filter.GatewayFilterChain chain) {
            return delegate.filter(exchange, chain);
        }

        @Override
        public int getOrder() {
            return order;
        }
    }
}
