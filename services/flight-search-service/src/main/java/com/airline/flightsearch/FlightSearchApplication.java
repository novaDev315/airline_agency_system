package com.airline.flightsearch;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;
import io.swagger.v3.oas.annotations.servers.Server;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Flight Search Service Application.
 *
 * Provides flight search capabilities with:
 * - GDS integration (Amadeus and mock client)
 * - Redis caching with configurable TTL
 * - Circuit breaker pattern for fault tolerance
 * - RESTful API for flight search operations
 */
@Slf4j
@SpringBootApplication
@EnableAsync
@ConfigurationPropertiesScan
@OpenAPIDefinition(
        info = @Info(
                title = "Flight Search Service API",
                version = "1.0.0",
                description = "API for searching flights, retrieving offers, and accessing reference data",
                contact = @Contact(
                        name = "Airline Booking System",
                        email = "support@airline.com"
                ),
                license = @License(
                        name = "Proprietary",
                        url = "https://airline.com/license"
                )
        ),
        servers = {
                @Server(url = "/", description = "Default server"),
                @Server(url = "http://localhost:8082", description = "Local development")
        }
)
public class FlightSearchApplication {

    public static void main(String[] args) {
        log.info("Starting Flight Search Service...");
        SpringApplication.run(FlightSearchApplication.class, args);
        log.info("Flight Search Service started successfully");
    }
}
