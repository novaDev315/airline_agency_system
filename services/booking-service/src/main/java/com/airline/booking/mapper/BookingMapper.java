package com.airline.booking.mapper;

import com.airline.booking.dto.BookingDetailsDto;
import com.airline.booking.dto.BookingResponse;
import com.airline.booking.dto.PassengerDto;
import com.airline.booking.entity.Booking;
import com.airline.booking.entity.BookingPassenger;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Mapper for converting between Booking entities and DTOs
 */
@Component
public class BookingMapper {

    /**
     * Map Booking entity to BookingResponse DTO
     */
    public BookingResponse toBookingResponse(Booking booking) {
        if (booking == null) {
            return null;
        }

        return BookingResponse.builder()
            .id(booking.getId())
            .bookingReference(booking.getBookingReference())
            .userId(booking.getUserId())
            .flightId(booking.getFlightId())
            .bookingStatus(booking.getBookingStatus())
            .totalAmount(booking.getTotalAmount())
            .currency(booking.getCurrency())
            .contactEmail(booking.getContactEmail())
            .contactPhone(booking.getContactPhone())
            .gdsPnr(booking.getGdsPnr())
            .paymentIntentId(booking.getPaymentIntentId())
            .expiresAt(booking.getExpiresAt())
            .passengers(toPassengerDtos(booking.getPassengers()))
            .createdAt(booking.getCreatedAt())
            .updatedAt(booking.getUpdatedAt())
            .build();
    }

    /**
     * Map Booking entity to BookingDetailsDto with state history
     */
    public BookingDetailsDto toBookingDetailsDto(Booking booking) {
        if (booking == null) {
            return null;
        }

        return BookingDetailsDto.builder()
            .id(booking.getId())
            .bookingReference(booking.getBookingReference())
            .userId(booking.getUserId())
            .flightId(booking.getFlightId())
            .bookingStatus(booking.getBookingStatus())
            .totalAmount(booking.getTotalAmount())
            .currency(booking.getCurrency())
            .contactEmail(booking.getContactEmail())
            .contactPhone(booking.getContactPhone())
            .gdsPnr(booking.getGdsPnr())
            .paymentIntentId(booking.getPaymentIntentId())
            .expiresAt(booking.getExpiresAt())
            .passengers(toPassengerDtos(booking.getPassengers()))
            .stateHistory(booking.getStateHistory().stream()
                .map(history -> BookingDetailsDto.StateHistoryDto.builder()
                    .fromStatus(history.getFromStatus())
                    .toStatus(history.getToStatus())
                    .reason(history.getReason())
                    .triggeredBy(history.getTriggeredBy())
                    .createdAt(history.getCreatedAt())
                    .build())
                .collect(Collectors.toList()))
            .createdAt(booking.getCreatedAt())
            .updatedAt(booking.getUpdatedAt())
            .build();
    }

    /**
     * Map BookingPassenger entities to PassengerDtos
     */
    private List<PassengerDto> toPassengerDtos(List<BookingPassenger> passengers) {
        if (passengers == null) {
            return null;
        }

        return passengers.stream()
            .map(this::toPassengerDto)
            .collect(Collectors.toList());
    }

    /**
     * Map BookingPassenger entity to PassengerDto
     */
    private PassengerDto toPassengerDto(BookingPassenger passenger) {
        if (passenger == null) {
            return null;
        }

        return PassengerDto.builder()
            .firstName(passenger.getFirstName())
            .lastName(passenger.getLastName())
            .dateOfBirth(passenger.getDateOfBirth())
            .passportNumber(passenger.getPassportNumber())
            .nationality(passenger.getNationality())
            .seatPreference(passenger.getSeatPreference())
            .mealPreference(passenger.getMealPreference())
            .seatNumber(passenger.getSeatNumber())
            .ticketNumber(passenger.getTicketNumber())
            .build();
    }
}
