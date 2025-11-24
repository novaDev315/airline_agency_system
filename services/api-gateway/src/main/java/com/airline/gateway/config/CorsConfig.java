package com.airline.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * CORS configuration for the API Gateway.
 * <p>
 * Centralizes CORS handling for all downstream services.
 */
@Configuration
public class CorsConfig {

    @Value("${gateway.cors.allowed-origins:http://localhost:3000}")
    private String[] allowedOrigins;

    @Value("${gateway.cors.allowed-methods:GET,POST,PUT,DELETE,PATCH,OPTIONS}")
    private String[] allowedMethods;

    @Value("${gateway.cors.allowed-headers:*}")
    private String[] allowedHeaders;

    @Value("${gateway.cors.exposed-headers:Authorization,X-Request-ID,X-Correlation-ID}")
    private String[] exposedHeaders;

    @Value("${gateway.cors.allow-credentials:true}")
    private boolean allowCredentials;

    @Value("${gateway.cors.max-age:3600}")
    private long maxAge;

    @Bean
    public CorsWebFilter corsWebFilter() {
        CorsConfiguration corsConfig = new CorsConfiguration();

        // Configure allowed origins
        corsConfig.setAllowedOrigins(Arrays.asList(allowedOrigins));

        // Configure allowed methods
        corsConfig.setAllowedMethods(Arrays.asList(allowedMethods));

        // Configure allowed headers
        if (allowedHeaders.length == 1 && "*".equals(allowedHeaders[0])) {
            corsConfig.addAllowedHeader("*");
        } else {
            corsConfig.setAllowedHeaders(Arrays.asList(allowedHeaders));
        }

        // Configure exposed headers
        corsConfig.setExposedHeaders(Arrays.asList(exposedHeaders));

        // Configure credentials support
        corsConfig.setAllowCredentials(allowCredentials);

        // Configure max age for preflight cache
        corsConfig.setMaxAge(maxAge);

        // Apply to all paths
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", corsConfig);

        return new CorsWebFilter(source);
    }
}
