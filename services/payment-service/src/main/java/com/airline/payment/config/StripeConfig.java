package com.airline.payment.config;

import com.stripe.Stripe;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration for Stripe payment gateway
 */
@Configuration
@Slf4j
@Getter
public class StripeConfig {

    @Value("${stripe.api-key}")
    private String apiKey;

    @Value("${stripe.webhook-secret}")
    private String webhookSecret;

    @Value("${stripe.currency:USD}")
    private String currency;

    @Value("${payment.authorization-hold-days:7}")
    private int authorizationHoldDays;

    @Value("${payment.refund-window-days:30}")
    private int refundWindowDays;

    /**
     * Initialize Stripe SDK with API key
     */
    @PostConstruct
    public void init() {
        if (apiKey == null || apiKey.isBlank()) {
            log.error("Stripe API key is not configured");
            throw new IllegalStateException("Stripe API key must be configured");
        }

        Stripe.apiKey = apiKey;
        log.info("Stripe SDK initialized successfully with currency: {}", currency);
    }
}
