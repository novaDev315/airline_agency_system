package com.airline.booking.saga;

import com.airline.booking.entity.BookingStateHistory;
import com.airline.booking.entity.BookingStatus;
import com.airline.booking.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.UUID;

/**
 * Saga step: Reserve flight seats with flight-search-service
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ReserveFlightStep implements SagaStep<BookingSagaContext> {

    private final BookingRepository bookingRepository;
    private final RestTemplate restTemplate;

    @Override
    public BookingSagaContext execute(BookingSagaContext context) throws Exception {
        log.info("Executing ReserveFlightStep for booking: {}",
            context.getBooking().getBookingReference());

        try {
            // In a real implementation, this would call the flight-search-service API
            // to reserve seats for the flight
            // For now, we'll simulate the reservation

            String flightId = context.getBooking().getFlightId();
            int passengerCount = context.getBooking().getPassengers().size();

            // Simulate flight reservation API call
            // POST /api/v1/flights/{flightId}/reserve
            // Body: { "passengerCount": X, "bookingId": "..." }

            log.info("Reserving {} seats for flight: {}", passengerCount, flightId);

            // Simulated reservation response
            String reservationId = UUID.randomUUID().toString();
            context.setFlightReserved(true);
            context.setFlightReservationId(reservationId);

            // Update booking status
            var booking = context.getBooking();
            booking.setBookingStatus(BookingStatus.PASSENGER_DETAILS);

            BookingStateHistory stateHistory = BookingStateHistory.builder()
                .fromStatus(BookingStatus.INITIATED)
                .toStatus(BookingStatus.PASSENGER_DETAILS)
                .reason("Flight seats reserved")
                .triggeredBy("SYSTEM")
                .metadata("{\"reservationId\":\"" + reservationId + "\"}")
                .build();
            booking.addStateHistory(stateHistory);

            bookingRepository.save(booking);

            log.info("Flight reservation successful: reservationId={}", reservationId);
            return context;

        } catch (Exception e) {
            log.error("Failed to reserve flight for booking: {}",
                context.getBooking().getBookingReference(), e);
            throw e;
        }
    }

    @Override
    public BookingSagaContext compensate(BookingSagaContext context) {
        log.info("Compensating ReserveFlightStep for booking: {}",
            context.getBooking().getBookingReference());

        if (context.isFlightReserved() && context.getFlightReservationId() != null) {
            try {
                // Call flight-search-service to release reserved seats
                // DELETE /api/v1/flights/reservations/{reservationId}

                log.info("Releasing flight reservation: {}", context.getFlightReservationId());

                // Simulate API call
                context.setFlightReserved(false);

                log.info("Flight reservation released successfully");

            } catch (Exception e) {
                log.error("Failed to release flight reservation: {}",
                    context.getFlightReservationId(), e);
                // In production, this should trigger alerts for manual intervention
            }
        }

        return context;
    }

    @Override
    public String getStepName() {
        return "ReserveFlight";
    }
}
