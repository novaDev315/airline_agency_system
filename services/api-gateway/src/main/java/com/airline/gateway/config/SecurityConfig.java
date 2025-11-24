package com.airline.gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

/**
 * Security configuration for the API Gateway.
 * <p>
 * Since the gateway handles authentication via JWT tokens in filters,
 * Spring Security is configured to permit all requests at this level.
 * Individual services handle their own authorization.
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    /**
     * Public endpoints that don't require authentication.
     */
    private static final String[] PUBLIC_ENDPOINTS = {
            "/api/v1/auth/**",
            "/api/v1/public/**",
            "/actuator/health",
            "/actuator/health/**",
            "/actuator/info",
            "/actuator/prometheus",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/v3/api-docs/**",
            "/webjars/**",
            "/fallback/**"
    };

    @Bean
    public SecurityWebFilterChain springSecurityFilterChain(ServerHttpSecurity http) {
        return http
                // Disable CSRF for stateless API
                .csrf(ServerHttpSecurity.CsrfSpec::disable)

                // Disable form login (we use JWT)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)

                // Disable HTTP Basic auth
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)

                // Configure authorization
                .authorizeExchange(exchanges -> exchanges
                        // Public endpoints
                        .pathMatchers(PUBLIC_ENDPOINTS).permitAll()
                        // All other requests are handled by our custom filter
                        .anyExchange().permitAll()
                )

                .build();
    }
}
