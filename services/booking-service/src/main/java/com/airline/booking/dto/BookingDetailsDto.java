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
 * Detailed booking response with state history
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingDetailsDto {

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
    private List<StateHistoryDto> stateHistory;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StateHistoryDto {
        private BookingStatus fromStatus;
        private BookingStatus toStatus;
        private String reason;
        private String triggeredBy;
        private LocalDateTime createdAt;
    }
}
