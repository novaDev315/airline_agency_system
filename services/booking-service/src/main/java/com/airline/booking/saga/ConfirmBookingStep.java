package com.airline.booking.saga;

import com.airline.booking.entity.BookingPassenger;
import com.airline.booking.entity.BookingStateHistory;
import com.airline.booking.entity.BookingStatus;
import com.airline.booking.kafka.BookingEventProducer;
import com.airline.booking.kafka.event.BookingConfirmedEvent;
import com.airline.booking.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Saga step: Confirm booking and issue tickets
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ConfirmBookingStep implements SagaStep<BookingSagaContext> {

    private final BookingRepository bookingRepository;
    private final BookingEventProducer eventProducer;

    @Override
    public BookingSagaContext execute(BookingSagaContext context) throws Exception {
        log.info("Executing ConfirmBookingStep for booking: {}",
            context.getBooking().getBookingReference());

        try {
            var booking = context.getBooking();

            // Simulate ticket issuance with GDS
            // In a real implementation, this would call Amadeus or similar GDS
            String gdsPnr = generatePnr();
            booking.setGdsPnr(gdsPnr);

            // Generate ticket numbers for passengers
            for (BookingPassenger passenger : booking.getPassengers()) {
                String ticketNumber = generateTicketNumber();
                passenger.setTicketNumber(ticketNumber);

                // Simulate seat assignment
                passenger.setSeatNumber(generateSeatNumber());
            }

            // Update booking status to CONFIRMED
            booking.setBookingStatus(BookingStatus.CONFIRMED);

            BookingStateHistory stateHistory = BookingStateHistory.builder()
                .fromStatus(BookingStatus.PAYMENT_AUTHORIZED)
                .toStatus(BookingStatus.CONFIRMED)
                .reason("Booking confirmed and tickets issued")
                .triggeredBy("SYSTEM")
                .metadata("{\"gdsPnr\":\"" + gdsPnr + "\"}")
                .build();
            booking.addStateHistory(stateHistory);

            bookingRepository.save(booking);

            // Publish booking confirmed event
            List<BookingConfirmedEvent.PassengerInfo> passengerInfos = booking.getPassengers().stream()
                .map(p -> BookingConfirmedEvent.PassengerInfo.builder()
                    .firstName(p.getFirstName())
                    .lastName(p.getLastName())
                    .ticketNumber(p.getTicketNumber())
                    .seatNumber(p.getSeatNumber())
                    .build())
                .collect(Collectors.toList());

            BookingConfirmedEvent event = BookingConfirmedEvent.builder()
                .bookingId(booking.getId())
                .bookingReference(booking.getBookingReference())
                .userId(booking.getUserId())
                .flightId(booking.getFlightId())
                .gdsPnr(booking.getGdsPnr())
                .totalAmount(booking.getTotalAmount())
                .currency(booking.getCurrency())
                .contactEmail(booking.getContactEmail())
                .contactPhone(booking.getContactPhone())
                .passengers(passengerInfos)
                .timestamp(LocalDateTime.now())
                .build();

            eventProducer.publishBookingConfirmed(event);

            log.info("Booking confirmed successfully: {}, PNR: {}",
                booking.getBookingReference(), gdsPnr);
            return context;

        } catch (Exception e) {
            log.error("Failed to confirm booking: {}",
                context.getBooking().getBookingReference(), e);
            throw e;
        }
    }

    @Override
    public BookingSagaContext compensate(BookingSagaContext context) {
        log.info("Compensating ConfirmBookingStep for booking: {}",
            context.getBooking().getBookingReference());

        var booking = context.getBooking();
        if (booking.getGdsPnr() != null) {
            try {
                // In a real implementation, this would call GDS to cancel the PNR
                log.info("Cancelling GDS PNR: {}", booking.getGdsPnr());

                // Update booking status
                booking.setBookingStatus(BookingStatus.CANCELLED);

                BookingStateHistory stateHistory = BookingStateHistory.builder()
                    .fromStatus(BookingStatus.CONFIRMED)
                    .toStatus(BookingStatus.CANCELLED)
                    .reason("Saga compensation - confirmation rollback")
                    .triggeredBy("SYSTEM")
                    .build();
                booking.addStateHistory(stateHistory);

                bookingRepository.save(booking);

                log.info("GDS PNR cancelled successfully");

            } catch (Exception e) {
                log.error("Failed to cancel GDS PNR: {}", booking.getGdsPnr(), e);
                // This requires manual intervention
            }
        }

        return context;
    }

    @Override
    public String getStepName() {
        return "ConfirmBooking";
    }

    /**
     * Generate GDS PNR (6-character alphanumeric)
     */
    private String generatePnr() {
        return "PNR" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    /**
     * Generate e-ticket number (13 digits)
     */
    private String generateTicketNumber() {
        long timestamp = System.currentTimeMillis();
        return String.format("%013d", timestamp % 10000000000000L);
    }

    /**
     * Generate seat number (e.g., 12A, 23F)
     */
    private String generateSeatNumber() {
        int row = (int) (Math.random() * 30) + 1;
        char seat = (char) ('A' + (int) (Math.random() * 6));
        return row + String.valueOf(seat);
    }
}
