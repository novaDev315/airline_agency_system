package com.airline.flightsearch.config;

import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutHandler;
import io.netty.handler.timeout.WriteTimeoutHandler;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.ExchangeStrategies;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * Configuration for Amadeus GDS API integration.
 * Provides WebClient configuration with appropriate timeouts, logging, and error handling.
 */
@Slf4j
@Configuration
@ConfigurationProperties(prefix = "amadeus")
@Getter
@Setter
public class AmadeusConfig {

    /**
     * Amadeus API key for authentication.
     */
    private String apiKey;

    /**
     * Amadeus API secret for authentication.
     */
    private String apiSecret;

    /**
     * Base URL for Amadeus API (test or production).
     */
    private String baseUrl = "https://test.api.amadeus.com";

    /**
     * Connection timeout in milliseconds.
     */
    private int connectTimeoutMs = 5000;

    /**
     * Read timeout in milliseconds.
     */
    private int readTimeoutMs = 10000;

    /**
     * Write timeout in milliseconds.
     */
    private int writeTimeoutMs = 5000;

    /**
     * Maximum memory size for response buffer (16MB).
     */
    private int maxInMemorySize = 16 * 1024 * 1024;

    /**
     * Creates WebClient configured for Amadeus API calls.
     */
    @Bean
    public WebClient amadeusWebClient() {
        // Configure HTTP client with timeouts
        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, connectTimeoutMs)
                .responseTimeout(Duration.ofMillis(readTimeoutMs))
                .doOnConnected(conn -> conn
                        .addHandlerLast(new ReadTimeoutHandler(readTimeoutMs, TimeUnit.MILLISECONDS))
                        .addHandlerLast(new WriteTimeoutHandler(writeTimeoutMs, TimeUnit.MILLISECONDS)));

        // Configure exchange strategies for larger responses
        ExchangeStrategies exchangeStrategies = ExchangeStrategies.builder()
                .codecs(configurer -> configurer
                        .defaultCodecs()
                        .maxInMemorySize(maxInMemorySize))
                .build();

        return WebClient.builder()
                .baseUrl(baseUrl)
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .exchangeStrategies(exchangeStrategies)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .filter(logRequest())
                .filter(logResponse())
                .build();
    }

    /**
     * Request logging filter for debugging.
     */
    private ExchangeFilterFunction logRequest() {
        return ExchangeFilterFunction.ofRequestProcessor(request -> {
            if (log.isDebugEnabled()) {
                log.debug("Amadeus API Request: {} {}",
                        request.method(), request.url());
            }
            return Mono.just(request);
        });
    }

    /**
     * Response logging filter for debugging.
     */
    private ExchangeFilterFunction logResponse() {
        return ExchangeFilterFunction.ofResponseProcessor(response -> {
            if (log.isDebugEnabled()) {
                log.debug("Amadeus API Response: status={}",
                        response.statusCode());
            }
            return Mono.just(response);
        });
    }

    /**
     * Returns OAuth2 token endpoint URL.
     */
    public String getTokenUrl() {
        return baseUrl + "/v1/security/oauth2/token";
    }

    /**
     * Returns flight offers search endpoint URL.
     */
    public String getFlightOffersUrl() {
        return baseUrl + "/v2/shopping/flight-offers";
    }

    /**
     * Returns flight offers pricing endpoint URL.
     */
    public String getFlightPricingUrl() {
        return baseUrl + "/v1/shopping/flight-offers/pricing";
    }

    /**
     * Returns airport search endpoint URL.
     */
    public String getAirportSearchUrl() {
        return baseUrl + "/v1/reference-data/locations";
    }

    /**
     * Checks if this is using test environment.
     */
    public boolean isTestEnvironment() {
        return baseUrl.contains("test.api");
    }
}
