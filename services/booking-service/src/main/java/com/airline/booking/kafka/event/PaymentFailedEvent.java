package com.airline.booking.kafka.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Event consumed when payment fails
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentFailedEvent {

    private UUID bookingId;
    private String paymentIntentId;
    private String reason;
    private String errorCode;
    private LocalDateTime timestamp;
}
