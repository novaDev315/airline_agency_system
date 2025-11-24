package com.airline.booking.service;

import com.airline.booking.dto.*;
import com.airline.booking.entity.Booking;
import com.airline.booking.entity.BookingStatus;
import com.airline.booking.exception.BookingNotFoundException;
import com.airline.booking.exception.InvalidBookingStateException;
import com.airline.booking.kafka.BookingEventProducer;
import com.airline.booking.kafka.event.BookingCancelledEvent;
import com.airline.booking.mapper.BookingMapper;
import com.airline.booking.repository.BookingRepository;
import com.airline.booking.saga.BookingSagaContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Service for booking operations
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BookingService {

    private final BookingRepository bookingRepository;
    private final SagaOrchestratorService sagaOrchestratorService;
    private final BookingStateService bookingStateService;
    private final BookingEventProducer eventProducer;
    private final BookingMapper bookingMapper;

    /**
     * Create a new booking (initiates saga)
     */
    @Transactional
    public BookingResponse createBooking(CreateBookingRequest request) {
        log.info("Creating booking for user: {}", request.getUserId());

        // Start booking saga
        BookingSagaContext context = sagaOrchestratorService.startBookingSaga(request);

        // Map to response
        return bookingMapper.toBookingResponse(context.getBooking());
    }

    /**
     * Get booking by ID
     */
    public BookingResponse getBookingById(UUID bookingId) {
        log.info("Retrieving booking: {}", bookingId);

        Booking booking = bookingRepository.findById(bookingId)
            .orElseThrow(() -> new BookingNotFoundException("Booking not found: " + bookingId));

        return bookingMapper.toBookingResponse(booking);
    }

    /**
     * Get booking by reference
     */
    public BookingResponse getBookingByReference(String bookingReference) {
        log.info("Retrieving booking by reference: {}", bookingReference);

        Booking booking = bookingRepository.findByBookingReference(bookingReference)
            .orElseThrow(() -> new BookingNotFoundException("Booking not found: " + bookingReference));

        return bookingMapper.toBookingResponse(booking);
    }

    /**
     * Get booking details with state history
     */
    public BookingDetailsDto getBookingDetails(UUID bookingId) {
        log.info("Retrieving booking details: {}", bookingId);

        Booking booking = bookingRepository.findById(bookingId)
            .orElseThrow(() -> new BookingNotFoundException("Booking not found: " + bookingId));

        return bookingMapper.toBookingDetailsDto(booking);
    }

    /**
     * Get all bookings for a user
     */
    public List<BookingResponse> getUserBookings(String userId) {
        log.info("Retrieving bookings for user: {}", userId);

        List<Booking> bookings = bookingRepository.findByUserIdOrderByCreatedAtDesc(userId);

        return bookings.stream()
            .map(bookingMapper::toBookingResponse)
            .collect(Collectors.toList());
    }

    /**
     * Cancel booking
     */
    @Transactional
    public BookingResponse cancelBooking(UUID bookingId, CancelBookingRequest request) {
        log.info("Cancelling booking: {}", bookingId);

        Booking booking = bookingRepository.findById(bookingId)
            .orElseThrow(() -> new BookingNotFoundException("Booking not found: " + bookingId));

        // Check if booking can be cancelled
        if (!booking.isCancellable()) {
            throw new InvalidBookingStateException(
                "Booking cannot be cancelled in current state: " + booking.getBookingStatus());
        }

        // Transition to cancelled
        booking = bookingStateService.transitionState(
            booking,
            BookingStatus.CANCELLED,
            request.getReason(),
            request.getCancelledBy() != null ? request.getCancelledBy() : "USER"
        );

        // Publish cancellation event
        BookingCancelledEvent event = BookingCancelledEvent.builder()
            .bookingId(booking.getId())
            .bookingReference(booking.getBookingReference())
            .userId(booking.getUserId())
            .flightId(booking.getFlightId())
            .reason(request.getReason())
            .cancelledBy(request.getCancelledBy())
            .refundRequested(request.isProcessRefund())
            .timestamp(LocalDateTime.now())
            .build();

        eventProducer.publishBookingCancelled(event);

        log.info("Booking cancelled: {}", booking.getBookingReference());

        return bookingMapper.toBookingResponse(booking);
    }

    /**
     * Get booking state history
     */
    public List<BookingDetailsDto.StateHistoryDto> getBookingHistory(UUID bookingId) {
        log.info("Retrieving state history for booking: {}", bookingId);

        // Verify booking exists
        if (!bookingRepository.existsById(bookingId)) {
            throw new BookingNotFoundException("Booking not found: " + bookingId);
        }

        return bookingStateService.getStateHistory(bookingId).stream()
            .map(history -> BookingDetailsDto.StateHistoryDto.builder()
                .fromStatus(history.getFromStatus())
                .toStatus(history.getToStatus())
                .reason(history.getReason())
                .triggeredBy(history.getTriggeredBy())
                .createdAt(history.getCreatedAt())
                .build())
            .collect(Collectors.toList());
    }

    /**
     * Clean up expired bookings (scheduled task)
     */
    @Transactional
    public void cleanupExpiredBookings() {
        log.info("Cleaning up expired bookings");

        List<BookingStatus> excludeStatuses = List.of(
            BookingStatus.CONFIRMED,
            BookingStatus.CANCELLED,
            BookingStatus.REFUNDED
        );

        List<Booking> expiredBookings = bookingRepository.findExpiredBookings(
            LocalDateTime.now(),
            excludeStatuses
        );

        for (Booking booking : expiredBookings) {
            try {
                log.info("Expiring booking: {}", booking.getBookingReference());

                bookingStateService.transitionState(
                    booking,
                    BookingStatus.CANCELLED,
                    "Booking expired",
                    "SYSTEM"
                );

                // Publish cancellation event
                BookingCancelledEvent event = BookingCancelledEvent.builder()
                    .bookingId(booking.getId())
                    .bookingReference(booking.getBookingReference())
                    .userId(booking.getUserId())
                    .flightId(booking.getFlightId())
                    .reason("Booking expired")
                    .cancelledBy("SYSTEM")
                    .refundRequested(false)
                    .timestamp(LocalDateTime.now())
                    .build();

                eventProducer.publishBookingCancelled(event);

            } catch (Exception e) {
                log.error("Failed to expire booking: {}", booking.getBookingReference(), e);
            }
        }

        log.info("Cleaned up {} expired bookings", expiredBookings.size());
    }
}
