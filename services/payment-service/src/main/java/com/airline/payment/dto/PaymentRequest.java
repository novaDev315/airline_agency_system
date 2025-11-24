package com.airline.payment.dto;

import com.airline.payment.entity.PaymentMethod;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Request DTO for creating a new payment
 * Uses Stripe payment method ID (tokenized via Stripe.js on frontend)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentRequest {

    @NotBlank(message = "Booking ID is required")
    private String bookingId;

    @NotBlank(message = "Payment method ID is required")
    private String paymentMethodId; // From Stripe.js tokenization

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
    @Digits(integer = 10, fraction = 2, message = "Amount must have max 2 decimal places")
    private BigDecimal amount;

    @NotBlank(message = "Currency is required")
    @Size(min = 3, max = 3, message = "Currency must be 3 characters (ISO 4217)")
    @Pattern(regexp = "[A-Z]{3}", message = "Currency must be uppercase ISO 4217 code")
    private String currency;

    @NotBlank(message = "Customer email is required")
    @Email(message = "Invalid email format")
    private String customerEmail;

    private String customerName;

    @NotNull(message = "Payment method type is required")
    private PaymentMethod paymentMethod;

    /**
     * Metadata for tracking purposes (booking ref, flight info, etc.)
     * This will NOT contain any sensitive card data
     */
    private Map<String, String> metadata;

    /**
     * Optional idempotency key to prevent duplicate charges
     */
    private String idempotencyKey;
}
