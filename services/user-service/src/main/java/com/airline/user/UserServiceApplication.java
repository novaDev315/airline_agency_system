package com.airline.user;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Main application class for the User Service.
 *
 * <p>This microservice handles user authentication and profile management
 * for the Airline Booking System. It provides:</p>
 * <ul>
 *   <li>User registration with email verification</li>
 *   <li>JWT-based authentication (access + refresh tokens)</li>
 *   <li>Password management (reset, change)</li>
 *   <li>User profile management</li>
 *   <li>Role-based access control (CUSTOMER, AGENT, ADMIN)</li>
 * </ul>
 *
 * @author Airline Booking Team
 * @version 1.0.0
 */
@SpringBootApplication
@EnableScheduling
@OpenAPIDefinition(
        info = @Info(
                title = "User Service API",
                version = "1.0.0",
                description = "User authentication and profile management service for the Airline Booking System",
                contact = @Contact(
                        name = "Airline Booking Team",
                        email = "support@airlinebooking.com"
                ),
                license = @License(
                        name = "Proprietary",
                        url = "https://airlinebooking.com/license"
                )
        ),
        servers = {
                @Server(url = "http://localhost:8081", description = "Development Server"),
                @Server(url = "https://api.airlinebooking.com/users", description = "Production Server")
        }
)
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        in = SecuritySchemeIn.HEADER,
        description = "JWT authentication token"
)
public class UserServiceApplication {

    /**
     * Application entry point.
     *
     * @param args command line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(UserServiceApplication.class, args);
    }
}
