package com.airline.notification;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Main application class for Notification Service.
 *
 * This service handles:
 * - Email notifications via SendGrid
 * - SMS notifications via Twilio
 * - Kafka event consumption for booking and payment events
 * - Retry mechanism with exponential backoff
 * - Dead letter queue for permanently failed notifications
 * - Template-based email rendering with Thymeleaf
 */
@SpringBootApplication
@EnableConfigurationProperties
@EnableScheduling
public class NotificationServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(NotificationServiceApplication.class, args);
    }
}
