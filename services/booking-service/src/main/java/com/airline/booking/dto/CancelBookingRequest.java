package com.airline.booking.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for cancelling a booking
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CancelBookingRequest {

    @NotBlank(message = "Cancellation reason is required")
    private String reason;

    /**
     * User requesting the cancellation
     */
    private String cancelledBy;

    /**
     * Whether to process refund (if applicable)
     */
    @Builder.Default
    private boolean processRefund = true;
}
