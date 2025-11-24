package com.airline.payment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Payment Service Application
 *
 * Handles payment processing with Stripe integration:
 * - Payment authorization (hold funds)
 * - Payment capture (charge funds)
 * - Payment cancellation
 * - Refund processing
 * - Webhook handling for Stripe events
 * - Kafka event integration with booking service
 *
 * PCI Compliance:
 * - Never stores raw card numbers or CVV
 * - Uses Stripe tokenization via Stripe.js
 * - Encrypts sensitive fields
 * - Maintains complete audit trail
 * - Filters sensitive data from logs
 *
 * @author Airline Booking System
 * @version 1.0.0
 */
@SpringBootApplication
@EnableJpaRepositories
@EnableKafka
@EnableScheduling
public class PaymentServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(PaymentServiceApplication.class, args);
    }
}
