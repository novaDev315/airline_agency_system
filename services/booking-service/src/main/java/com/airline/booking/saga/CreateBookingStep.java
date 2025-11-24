package com.airline.booking.saga;

import com.airline.booking.entity.Booking;
import com.airline.booking.entity.BookingPassenger;
import com.airline.booking.entity.BookingStateHistory;
import com.airline.booking.entity.BookingStatus;
import com.airline.booking.kafka.BookingEventProducer;
import com.airline.booking.kafka.event.BookingCreatedEvent;
import com.airline.booking.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Random;
import java.util.UUID;

/**
 * Saga step: Create booking record in database
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CreateBookingStep implements SagaStep<BookingSagaContext> {

    private final BookingRepository bookingRepository;
    private final BookingEventProducer eventProducer;

    @Value("${booking.expiry-minutes:15}")
    private int expiryMinutes;

    @Override
    public BookingSagaContext execute(BookingSagaContext context) throws Exception {
        log.info("Executing CreateBookingStep for user: {}", context.getRequest().getUserId());

        try {
            // Check for idempotency
            if (context.getRequest().getIdempotencyKey() != null) {
                var existing = bookingRepository.findByIdempotencyKey(context.getRequest().getIdempotencyKey());
                if (existing.isPresent()) {
                    log.info("Booking already exists for idempotency key: {}", context.getRequest().getIdempotencyKey());
                    context.setBooking(existing.get());
                    return context;
                }
            }

            // Create booking entity
            Booking booking = Booking.builder()
                .bookingReference(generateBookingReference())
                .userId(context.getRequest().getUserId())
                .flightId(context.getRequest().getFlightOfferId())
                .bookingStatus(BookingStatus.INITIATED)
                .totalAmount(context.getRequest().getTotalAmount())
                .currency(context.getRequest().getCurrency())
                .contactEmail(context.getRequest().getContactEmail())
                .contactPhone(context.getRequest().getContactPhone())
                .paymentMethodId(context.getRequest().getPaymentMethodId())
                .idempotencyKey(context.getRequest().getIdempotencyKey())
                .expiresAt(LocalDateTime.now().plusMinutes(expiryMinutes))
                .build();

            // Add passengers
            context.getRequest().getPassengers().forEach(passengerDto -> {
                BookingPassenger passenger = BookingPassenger.builder()
                    .firstName(passengerDto.getFirstName())
                    .lastName(passengerDto.getLastName())
                    .dateOfBirth(passengerDto.getDateOfBirth())
                    .passportNumber(passengerDto.getPassportNumber())
                    .nationality(passengerDto.getNationality())
                    .seatPreference(passengerDto.getSeatPreference())
                    .mealPreference(passengerDto.getMealPreference())
                    .build();
                booking.addPassenger(passenger);
            });

            // Add initial state history
            BookingStateHistory stateHistory = BookingStateHistory.builder()
                .fromStatus(null)
                .toStatus(BookingStatus.INITIATED)
                .reason("Booking initiated")
                .triggeredBy("SYSTEM")
                .build();
            booking.addStateHistory(stateHistory);

            // Save booking
            booking = bookingRepository.save(booking);
            context.setBooking(booking);

            // Publish booking created event
            BookingCreatedEvent event = BookingCreatedEvent.builder()
                .bookingId(booking.getId())
                .bookingReference(booking.getBookingReference())
                .userId(booking.getUserId())
                .flightId(booking.getFlightId())
                .totalAmount(booking.getTotalAmount())
                .currency(booking.getCurrency())
                .contactEmail(booking.getContactEmail())
                .passengerCount(booking.getPassengers().size())
                .timestamp(LocalDateTime.now())
                .build();
            eventProducer.publishBookingCreated(event);

            log.info("Booking created successfully: {}", booking.getBookingReference());
            return context;

        } catch (Exception e) {
            log.error("Failed to create booking", e);
            throw e;
        }
    }

    @Override
    public BookingSagaContext compensate(BookingSagaContext context) {
        log.info("Compensating CreateBookingStep for booking: {}",
            context.getBooking() != null ? context.getBooking().getBookingReference() : "N/A");

        if (context.getBooking() != null) {
            // Mark booking as cancelled
            Booking booking = context.getBooking();
            booking.setBookingStatus(BookingStatus.CANCELLED);

            BookingStateHistory stateHistory = BookingStateHistory.builder()
                .fromStatus(booking.getBookingStatus())
                .toStatus(BookingStatus.CANCELLED)
                .reason("Saga compensation - booking creation failed")
                .triggeredBy("SYSTEM")
                .build();
            booking.addStateHistory(stateHistory);

            bookingRepository.save(booking);
            log.info("Booking cancelled during compensation: {}", booking.getBookingReference());
        }

        return context;
    }

    @Override
    public String getStepName() {
        return "CreateBooking";
    }

    /**
     * Generate unique 6-character booking reference
     */
    private String generateBookingReference() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        Random random = new Random();
        StringBuilder reference;

        do {
            reference = new StringBuilder();
            for (int i = 0; i < 6; i++) {
                reference.append(chars.charAt(random.nextInt(chars.length())));
            }
        } while (bookingRepository.existsByBookingReference(reference.toString()));

        return reference.toString();
    }
}
