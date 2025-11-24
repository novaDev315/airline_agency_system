package com.airline.booking.dto;

import com.airline.booking.entity.BookingStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Response DTO for booking information
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingResponse {

    private UUID id;
    private String bookingReference;
    private String userId;
    private String flightId;
    private BookingStatus bookingStatus;
    private BigDecimal totalAmount;
    private String currency;
    private String contactEmail;
    private String contactPhone;
    private String gdsPnr;
    private String paymentIntentId;
    private LocalDateTime expiresAt;
    private List<PassengerDto> passengers;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
