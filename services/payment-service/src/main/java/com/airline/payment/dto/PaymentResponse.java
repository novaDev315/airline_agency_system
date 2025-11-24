package com.airline.payment.dto;

import com.airline.payment.entity.PaymentMethod;
import com.airline.payment.entity.PaymentProvider;
import com.airline.payment.entity.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Response DTO for payment operations
 * Contains only non-sensitive payment information
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentResponse {

    private UUID id;
    private String bookingId;
    private PaymentMethod paymentMethod;
    private PaymentProvider paymentProvider;
    private String transactionId;
    private BigDecimal amount;
    private String currency;
    private PaymentStatus paymentStatus;
    private String cardLastFour;
    private String cardBrand;
    private String authorizationCode;
    private String customerEmail;
    private BigDecimal refundedAmount;
    private LocalDateTime authorizedAt;
    private LocalDateTime capturedAt;
    private LocalDateTime refundedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String failureReason;

    /**
     * Client secret for 3D Secure confirmation (only returned on authorization)
     */
    private String clientSecret;

    /**
     * Indicates if 3D Secure authentication is required
     */
    private Boolean requiresAction;
}
