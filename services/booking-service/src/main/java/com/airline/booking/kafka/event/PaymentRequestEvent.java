package com.airline.booking.kafka.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Event published to request payment processing
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentRequestEvent {

    private UUID bookingId;
    private String bookingReference;
    private String userId;
    private String paymentMethodId;
    private BigDecimal amount;
    private String currency;
    private String description;
    private LocalDateTime timestamp;
}
