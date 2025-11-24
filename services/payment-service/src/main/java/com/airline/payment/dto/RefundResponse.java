package com.airline.payment.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Response DTO for refund operations
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RefundResponse {

    private UUID paymentId;
    private String refundId; // Stripe refund ID
    private BigDecimal amount;
    private String currency;
    private String status; // succeeded, pending, failed
    private String reason;
    private LocalDateTime refundedAt;
    private BigDecimal totalRefundedAmount;
    private BigDecimal remainingRefundableAmount;
}
