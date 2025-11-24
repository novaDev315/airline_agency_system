package com.airline.gateway.exception;

import com.airline.common.dto.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.ConnectException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.concurrent.TimeoutException;

/**
 * Global exception handler for the API Gateway.
 * <p>
 * Handles all unhandled exceptions and returns consistent error responses.
 */
@Slf4j
@Order(-2)
@Component
public class GlobalExceptionHandler implements ErrorWebExceptionHandler {

    private final ObjectMapper objectMapper;

    public GlobalExceptionHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        ServerHttpResponse response = exchange.getResponse();
        String path = exchange.getRequest().getPath().value();
        String correlationId = exchange.getRequest().getHeaders().getFirst("X-Correlation-ID");

        ErrorResponse errorResponse;
        HttpStatus status;

        if (ex instanceof ResponseStatusException rse) {
            status = HttpStatus.valueOf(rse.getStatusCode().value());
            errorResponse = createErrorResponse(status, rse.getReason(), path, correlationId);
            log.warn("ResponseStatusException: status={}, reason={}, path={}",
                    status.value(), rse.getReason(), path);

        } else if (ex instanceof ConnectException) {
            status = HttpStatus.SERVICE_UNAVAILABLE;
            errorResponse = createErrorResponse(status,
                    "Service temporarily unavailable. Please try again later.", path, correlationId);
            log.error("Service connection error: path={}, error={}", path, ex.getMessage());

        } else if (ex instanceof TimeoutException) {
            status = HttpStatus.GATEWAY_TIMEOUT;
            errorResponse = createErrorResponse(status,
                    "Request timed out. Please try again.", path, correlationId);
            log.error("Request timeout: path={}", path);

        } else if (isCircuitBreakerException(ex)) {
            status = HttpStatus.SERVICE_UNAVAILABLE;
            errorResponse = createErrorResponse(status,
                    "Service is temporarily unavailable due to high error rates. Please try again later.",
                    path, correlationId);
            log.warn("Circuit breaker open: path={}", path);

        } else {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
            errorResponse = createErrorResponse(status,
                    "An unexpected error occurred. Please try again later.", path, correlationId);
            log.error("Unhandled exception: path={}, error={}", path, ex.getMessage(), ex);
        }

        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        try {
            String body = objectMapper.writeValueAsString(errorResponse);
            DataBuffer buffer = response.bufferFactory()
                    .wrap(body.getBytes(StandardCharsets.UTF_8));
            return response.writeWith(Mono.just(buffer));
        } catch (JsonProcessingException e) {
            log.error("Error serializing error response", e);
            return response.setComplete();
        }
    }

    /**
     * Creates a standardized error response.
     */
    private ErrorResponse createErrorResponse(HttpStatus status, String detail,
                                               String path, String correlationId) {
        return ErrorResponse.builder()
                .status(status.value())
                .title(status.getReasonPhrase())
                .detail(detail)
                .path(path)
                .traceId(correlationId)
                .timestamp(Instant.now())
                .build();
    }

    /**
     * Checks if the exception is related to circuit breaker.
     */
    private boolean isCircuitBreakerException(Throwable ex) {
        String exceptionName = ex.getClass().getName();
        return exceptionName.contains("CircuitBreaker") ||
                exceptionName.contains("CallNotPermittedException");
    }
}
