package com.airline.events.payment;

import com.airline.events.BaseEvent;
import com.airline.events.EventTopics;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Event published when a payment is authorized.
 * <p>
 * Indicates that funds have been held but not yet captured.
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PaymentAuthorizedEvent extends BaseEvent {

    private static final String EVENT_TYPE = "PAYMENT_AUTHORIZED";

    /**
     * Payment ID.
     */
    private UUID paymentId;

    /**
     * Associated booking ID.
     */
    private UUID bookingId;

    /**
     * Booking reference number.
     */
    private String bookingReference;

    /**
     * Authorized amount.
     */
    private BigDecimal amount;

    /**
     * Currency code.
     */
    private String currency;

    /**
     * Payment provider (e.g., STRIPE, PAYPAL).
     */
    private String paymentProvider;

    /**
     * Provider's transaction ID.
     */
    private String providerTransactionId;

    /**
     * Payment method type (e.g., CARD, BANK_TRANSFER).
     */
    private String paymentMethod;

    /**
     * Last 4 digits of card (if applicable).
     */
    private String cardLast4;

    /**
     * Card brand (if applicable).
     */
    private String cardBrand;

    /**
     * Authorization timestamp.
     */
    private LocalDateTime authorizedAt;

    /**
     * Authorization expiry time.
     */
    private LocalDateTime authorizationExpiry;

    @Override
    public String getEventType() {
        return EVENT_TYPE;
    }

    @Override
    public String getTopic() {
        return EventTopics.PAYMENT_AUTHORIZED;
    }
}
