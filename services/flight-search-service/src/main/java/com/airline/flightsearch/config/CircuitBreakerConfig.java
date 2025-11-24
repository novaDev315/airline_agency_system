package com.airline.flightsearch.config;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.core.registry.EntryAddedEvent;
import io.github.resilience4j.core.registry.EntryRemovedEvent;
import io.github.resilience4j.core.registry.EntryReplacedEvent;
import io.github.resilience4j.core.registry.RegistryEventConsumer;
import io.github.resilience4j.retry.RetryRegistry;
import io.github.resilience4j.timelimiter.TimeLimiterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Circuit breaker configuration for GDS service resilience.
 * Provides monitoring and event logging for circuit breaker state changes.
 */
@Slf4j
@Configuration
public class CircuitBreakerConfig {

    public static final String GDS_CIRCUIT_BREAKER = "gds";
    public static final String AMADEUS_CIRCUIT_BREAKER = "amadeus";

    /**
     * Registry event consumer for circuit breaker events.
     * Logs all circuit breaker state transitions for monitoring.
     */
    @Bean
    public RegistryEventConsumer<CircuitBreaker> circuitBreakerEventConsumer() {
        return new RegistryEventConsumer<>() {
            @Override
            public void onEntryAddedEvent(EntryAddedEvent<CircuitBreaker> entryAddedEvent) {
                CircuitBreaker circuitBreaker = entryAddedEvent.getAddedEntry();
                log.info("CircuitBreaker '{}' registered", circuitBreaker.getName());
                registerEventListeners(circuitBreaker);
            }

            @Override
            public void onEntryRemovedEvent(EntryRemovedEvent<CircuitBreaker> entryRemovedEvent) {
                log.info("CircuitBreaker '{}' removed",
                        entryRemovedEvent.getRemovedEntry().getName());
            }

            @Override
            public void onEntryReplacedEvent(EntryReplacedEvent<CircuitBreaker> entryReplacedEvent) {
                CircuitBreaker newCircuitBreaker = entryReplacedEvent.getNewEntry();
                log.info("CircuitBreaker '{}' replaced", newCircuitBreaker.getName());
                registerEventListeners(newCircuitBreaker);
            }
        };
    }

    /**
     * Registers event listeners for circuit breaker state changes.
     */
    private void registerEventListeners(CircuitBreaker circuitBreaker) {
        circuitBreaker.getEventPublisher()
                .onStateTransition(event -> {
                    log.warn("CircuitBreaker '{}' state transition: {} -> {}",
                            event.getCircuitBreakerName(),
                            event.getStateTransition().getFromState(),
                            event.getStateTransition().getToState());
                })
                .onFailureRateExceeded(event -> {
                    log.warn("CircuitBreaker '{}' failure rate exceeded: {}%",
                            event.getCircuitBreakerName(),
                            event.getFailureRate());
                })
                .onCallNotPermitted(event -> {
                    log.warn("CircuitBreaker '{}' call not permitted (circuit open)",
                            event.getCircuitBreakerName());
                })
                .onError(event -> {
                    log.debug("CircuitBreaker '{}' recorded error: {} - {}",
                            event.getCircuitBreakerName(),
                            event.getThrowable().getClass().getSimpleName(),
                            event.getThrowable().getMessage());
                })
                .onSuccess(event -> {
                    log.trace("CircuitBreaker '{}' call succeeded in {}ms",
                            event.getCircuitBreakerName(),
                            event.getElapsedDuration().toMillis());
                })
                .onSlowCallRateExceeded(event -> {
                    log.warn("CircuitBreaker '{}' slow call rate exceeded: {}%",
                            event.getCircuitBreakerName(),
                            event.getSlowCallRate());
                });
    }

    /**
     * Provides access to circuit breaker metrics for monitoring endpoints.
     */
    @Bean
    public CircuitBreakerMetricsProvider circuitBreakerMetricsProvider(
            CircuitBreakerRegistry circuitBreakerRegistry) {
        return new CircuitBreakerMetricsProvider(circuitBreakerRegistry);
    }

    /**
     * Helper class to provide circuit breaker metrics.
     */
    public static class CircuitBreakerMetricsProvider {

        private final CircuitBreakerRegistry registry;

        public CircuitBreakerMetricsProvider(CircuitBreakerRegistry registry) {
            this.registry = registry;
        }

        /**
         * Gets current state of a circuit breaker.
         */
        public String getState(String name) {
            return registry.circuitBreaker(name).getState().name();
        }

        /**
         * Gets failure rate of a circuit breaker.
         */
        public float getFailureRate(String name) {
            return registry.circuitBreaker(name).getMetrics().getFailureRate();
        }

        /**
         * Gets number of successful calls.
         */
        public long getSuccessfulCalls(String name) {
            return registry.circuitBreaker(name).getMetrics().getNumberOfSuccessfulCalls();
        }

        /**
         * Gets number of failed calls.
         */
        public long getFailedCalls(String name) {
            return registry.circuitBreaker(name).getMetrics().getNumberOfFailedCalls();
        }

        /**
         * Gets number of not permitted calls (when circuit is open).
         */
        public long getNotPermittedCalls(String name) {
            return registry.circuitBreaker(name).getMetrics().getNumberOfNotPermittedCalls();
        }

        /**
         * Gets slow call rate.
         */
        public float getSlowCallRate(String name) {
            return registry.circuitBreaker(name).getMetrics().getSlowCallRate();
        }

        /**
         * Checks if circuit breaker exists.
         */
        public boolean exists(String name) {
            return registry.getAllCircuitBreakers()
                    .stream()
                    .anyMatch(cb -> cb.getName().equals(name));
        }

        /**
         * Gets all circuit breaker names.
         */
        public java.util.List<String> getAllNames() {
            return registry.getAllCircuitBreakers()
                    .stream()
                    .map(CircuitBreaker::getName)
                    .toList();
        }
    }
}
