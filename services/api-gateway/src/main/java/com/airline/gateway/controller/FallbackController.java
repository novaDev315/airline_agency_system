package com.airline.gateway.controller;

import com.airline.common.dto.ApiResponse;
import com.airline.common.dto.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;

import java.time.Instant;

/**
 * Fallback controller for circuit breaker fallback routes.
 * <p>
 * Provides graceful degradation when downstream services are unavailable.
 */
@Slf4j
@RestController
@RequestMapping("/fallback")
public class FallbackController {

    @GetMapping("/user-service")
    public ResponseEntity<ApiResponse<Object>> userServiceFallback(ServerWebExchange exchange) {
        log.warn("User service fallback triggered for request: {}",
                exchange.getRequest().getPath().value());
        return createFallbackResponse("User service", exchange);
    }

    @GetMapping("/flight-search")
    public ResponseEntity<ApiResponse<Object>> flightSearchFallback(ServerWebExchange exchange) {
        log.warn("Flight search service fallback triggered for request: {}",
                exchange.getRequest().getPath().value());
        return createFallbackResponse("Flight search service", exchange);
    }

    @GetMapping("/booking-service")
    public ResponseEntity<ApiResponse<Object>> bookingServiceFallback(ServerWebExchange exchange) {
        log.warn("Booking service fallback triggered for request: {}",
                exchange.getRequest().getPath().value());
        return createFallbackResponse("Booking service", exchange);
    }

    @GetMapping("/payment-service")
    public ResponseEntity<ApiResponse<Object>> paymentServiceFallback(ServerWebExchange exchange) {
        log.warn("Payment service fallback triggered for request: {}",
                exchange.getRequest().getPath().value());
        return createFallbackResponse("Payment service", exchange);
    }

    @GetMapping("/notification-service")
    public ResponseEntity<ApiResponse<Object>> notificationServiceFallback(ServerWebExchange exchange) {
        log.warn("Notification service fallback triggered for request: {}",
                exchange.getRequest().getPath().value());
        return createFallbackResponse("Notification service", exchange);
    }

    /**
     * Creates a standardized fallback response.
     */
    private ResponseEntity<ApiResponse<Object>> createFallbackResponse(String serviceName,
                                                                         ServerWebExchange exchange) {
        String correlationId = exchange.getRequest().getHeaders().getFirst("X-Correlation-ID");

        ErrorResponse error = ErrorResponse.builder()
                .status(HttpStatus.SERVICE_UNAVAILABLE.value())
                .title("Service Unavailable")
                .detail(serviceName + " is temporarily unavailable. Please try again later.")
                .path(exchange.getRequest().getPath().value())
                .traceId(correlationId)
                .timestamp(Instant.now())
                .build();

        ApiResponse<Object> response = ApiResponse.builder()
                .success(false)
                .error(error)
                .timestamp(Instant.now())
                .traceId(correlationId)
                .build();

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(response);
    }
}
