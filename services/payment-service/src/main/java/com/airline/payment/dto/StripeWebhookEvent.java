package com.airline.payment.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * DTO for Stripe webhook events
 * Represents the structure of events sent by Stripe
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StripeWebhookEvent {

    private String id;
    private String type; // event type (e.g., payment_intent.succeeded)
    private String apiVersion;
    private Long created;
    private EventData data;
    private Boolean livemode;
    private Integer pendingWebhooks;
    private Map<String, Object> request;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EventData {
        private Map<String, Object> object;
        private Map<String, Object> previousAttributes;
    }
}
