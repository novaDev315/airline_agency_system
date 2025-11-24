package com.airline.gateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Logging filter for request/response tracking.
 * <p>
 * Adds correlation ID for distributed tracing and logs request details.
 */
@Slf4j
@Component
public class LoggingFilter implements GlobalFilter, Ordered {

    private static final String CORRELATION_ID_HEADER = "X-Correlation-ID";
    private static final String REQUEST_ID_HEADER = "X-Request-ID";
    private static final String START_TIME_ATTRIBUTE = "startTime";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();

        // Generate or use existing correlation ID
        String correlationId = getOrCreateCorrelationId(request);
        String requestId = UUID.randomUUID().toString().substring(0, 8);

        // Add correlation ID to request headers
        ServerHttpRequest modifiedRequest = request.mutate()
                .header(CORRELATION_ID_HEADER, correlationId)
                .header(REQUEST_ID_HEADER, requestId)
                .build();

        // Store start time for latency calculation
        exchange.getAttributes().put(START_TIME_ATTRIBUTE, System.currentTimeMillis());

        // Log incoming request
        logRequest(modifiedRequest, correlationId, requestId);

        return chain.filter(exchange.mutate().request(modifiedRequest).build())
                .then(Mono.fromRunnable(() -> {
                    // Add correlation ID to response headers
                    ServerHttpResponse response = exchange.getResponse();
                    response.getHeaders().add(CORRELATION_ID_HEADER, correlationId);
                    response.getHeaders().add(REQUEST_ID_HEADER, requestId);

                    // Log response
                    logResponse(exchange, correlationId, requestId);
                }));
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    /**
     * Gets existing correlation ID or creates a new one.
     */
    private String getOrCreateCorrelationId(ServerHttpRequest request) {
        String correlationId = request.getHeaders().getFirst(CORRELATION_ID_HEADER);
        if (correlationId == null || correlationId.isEmpty()) {
            correlationId = UUID.randomUUID().toString();
        }
        return correlationId;
    }

    /**
     * Logs incoming request details.
     */
    private void logRequest(ServerHttpRequest request, String correlationId, String requestId) {
        String method = request.getMethod().name();
        String path = request.getPath().value();
        String query = request.getURI().getQuery();
        String clientIp = extractClientIp(request);
        String userAgent = request.getHeaders().getFirst(HttpHeaders.USER_AGENT);

        log.info("Incoming request: correlationId={}, requestId={}, method={}, path={}, query={}, clientIp={}, userAgent={}",
                correlationId, requestId, method, path,
                query != null ? query : "-",
                clientIp,
                userAgent != null ? truncate(userAgent, 50) : "-");

        if (log.isDebugEnabled()) {
            log.debug("Request headers: correlationId={}, headers={}",
                    correlationId, sanitizeHeaders(request.getHeaders()));
        }
    }

    /**
     * Logs response details with latency.
     */
    private void logResponse(ServerWebExchange exchange, String correlationId, String requestId) {
        ServerHttpRequest request = exchange.getRequest();
        ServerHttpResponse response = exchange.getResponse();

        Long startTime = exchange.getAttribute(START_TIME_ATTRIBUTE);
        long latencyMs = startTime != null ? System.currentTimeMillis() - startTime : -1;

        String method = request.getMethod().name();
        String path = request.getPath().value();
        int status = response.getStatusCode() != null ? response.getStatusCode().value() : 0;

        // Log level based on status code
        if (status >= 500) {
            log.error("Response: correlationId={}, requestId={}, method={}, path={}, status={}, latencyMs={}",
                    correlationId, requestId, method, path, status, latencyMs);
        } else if (status >= 400) {
            log.warn("Response: correlationId={}, requestId={}, method={}, path={}, status={}, latencyMs={}",
                    correlationId, requestId, method, path, status, latencyMs);
        } else {
            log.info("Response: correlationId={}, requestId={}, method={}, path={}, status={}, latencyMs={}",
                    correlationId, requestId, method, path, status, latencyMs);
        }
    }

    /**
     * Extracts client IP from request.
     */
    private String extractClientIp(ServerHttpRequest request) {
        String xForwardedFor = request.getHeaders().getFirst("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }

        String xRealIp = request.getHeaders().getFirst("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty()) {
            return xRealIp;
        }

        if (request.getRemoteAddress() != null) {
            return request.getRemoteAddress().getAddress().getHostAddress();
        }

        return "unknown";
    }

    /**
     * Sanitizes headers for logging (removes sensitive data).
     */
    private String sanitizeHeaders(HttpHeaders headers) {
        StringBuilder sb = new StringBuilder("{");
        headers.forEach((name, values) -> {
            // Don't log sensitive headers
            if (name.equalsIgnoreCase("Authorization") ||
                    name.equalsIgnoreCase("Cookie") ||
                    name.equalsIgnoreCase("X-Api-Key")) {
                sb.append(name).append("=[REDACTED], ");
            } else {
                sb.append(name).append("=").append(values).append(", ");
            }
        });
        if (sb.length() > 1) {
            sb.setLength(sb.length() - 2);
        }
        sb.append("}");
        return sb.toString();
    }

    /**
     * Truncates a string to the specified length.
     */
    private String truncate(String str, int maxLength) {
        if (str == null) {
            return null;
        }
        return str.length() > maxLength ? str.substring(0, maxLength) + "..." : str;
    }
}
