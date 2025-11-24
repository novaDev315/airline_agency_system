package com.airline.booking.service;

import com.airline.booking.entity.Booking;
import com.airline.booking.entity.BookingStateHistory;
import com.airline.booking.entity.BookingStatus;
import com.airline.booking.exception.InvalidBookingStateException;
import com.airline.booking.repository.BookingRepository;
import com.airline.booking.repository.BookingStateHistoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Service for managing booking state transitions
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BookingStateService {

    private final BookingRepository bookingRepository;
    private final BookingStateHistoryRepository stateHistoryRepository;

    /**
     * Valid state transitions
     */
    private static final Map<BookingStatus, EnumSet<BookingStatus>> VALID_TRANSITIONS = Map.of(
        BookingStatus.INITIATED, EnumSet.of(BookingStatus.PASSENGER_DETAILS, BookingStatus.CANCELLED),
        BookingStatus.PASSENGER_DETAILS, EnumSet.of(BookingStatus.PAYMENT_PENDING, BookingStatus.CANCELLED),
        BookingStatus.PAYMENT_PENDING, EnumSet.of(BookingStatus.PAYMENT_AUTHORIZED, BookingStatus.CANCELLED),
        BookingStatus.PAYMENT_AUTHORIZED, EnumSet.of(BookingStatus.TICKETING, BookingStatus.CONFIRMED, BookingStatus.CANCELLED),
        BookingStatus.TICKETING, EnumSet.of(BookingStatus.CONFIRMED, BookingStatus.CANCELLED),
        BookingStatus.CONFIRMED, EnumSet.of(BookingStatus.CANCELLED),
        BookingStatus.CANCELLED, EnumSet.of(BookingStatus.REFUND_PENDING),
        BookingStatus.REFUND_PENDING, EnumSet.of(BookingStatus.REFUNDED),
        BookingStatus.REFUNDED, EnumSet.noneOf(BookingStatus.class)
    );

    /**
     * Transition booking to new state
     */
    @Transactional
    public Booking transitionState(UUID bookingId, BookingStatus newStatus, String reason, String triggeredBy) {
        Booking booking = bookingRepository.findById(bookingId)
            .orElseThrow(() -> new IllegalArgumentException("Booking not found: " + bookingId));

        return transitionState(booking, newStatus, reason, triggeredBy);
    }

    /**
     * Transition booking to new state
     */
    @Transactional
    public Booking transitionState(Booking booking, BookingStatus newStatus, String reason, String triggeredBy) {
        BookingStatus currentStatus = booking.getBookingStatus();

        // Validate transition
        if (!isValidTransition(currentStatus, newStatus)) {
            throw new InvalidBookingStateException(
                String.format("Invalid state transition from %s to %s for booking %s",
                    currentStatus, newStatus, booking.getBookingReference())
            );
        }

        log.info("Transitioning booking {} from {} to {}",
            booking.getBookingReference(), currentStatus, newStatus);

        // Update booking status
        booking.setBookingStatus(newStatus);

        // Add state history
        BookingStateHistory stateHistory = BookingStateHistory.builder()
            .booking(booking)
            .fromStatus(currentStatus)
            .toStatus(newStatus)
            .reason(reason)
            .triggeredBy(triggeredBy)
            .build();

        booking.addStateHistory(stateHistory);

        return bookingRepository.save(booking);
    }

    /**
     * Check if state transition is valid
     */
    public boolean isValidTransition(BookingStatus from, BookingStatus to) {
        EnumSet<BookingStatus> validNextStates = VALID_TRANSITIONS.get(from);
        return validNextStates != null && validNextStates.contains(to);
    }

    /**
     * Get state history for a booking
     */
    public List<BookingStateHistory> getStateHistory(UUID bookingId) {
        return stateHistoryRepository.findByBookingIdOrderByCreatedAtAsc(bookingId);
    }

    /**
     * Check if booking can be cancelled
     */
    public boolean canCancel(Booking booking) {
        return booking.isCancellable();
    }
}
