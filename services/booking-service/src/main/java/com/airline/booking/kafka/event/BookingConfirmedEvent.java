package com.airline.booking.kafka.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Event published when a booking is confirmed
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingConfirmedEvent {

    private UUID bookingId;
    private String bookingReference;
    private String userId;
    private String flightId;
    private String gdsPnr;
    private BigDecimal totalAmount;
    private String currency;
    private String contactEmail;
    private String contactPhone;
    private List<PassengerInfo> passengers;
    private LocalDateTime timestamp;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PassengerInfo {
        private String firstName;
        private String lastName;
        private String ticketNumber;
        private String seatNumber;
    }
}
