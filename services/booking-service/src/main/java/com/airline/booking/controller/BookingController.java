package com.airline.booking.controller;

import com.airline.booking.dto.*;
import com.airline.booking.service.BookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for booking operations
 */
@RestController
@RequestMapping("/api/v1/bookings")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Booking", description = "Booking management APIs")
public class BookingController {

    private final BookingService bookingService;

    /**
     * Create a new booking
     */
    @PostMapping
    @Operation(summary = "Create new booking", description = "Creates a new flight booking and initiates the booking saga")
    public ResponseEntity<BookingResponse> createBooking(@Valid @RequestBody CreateBookingRequest request) {
        log.info("Received request to create booking for user: {}", request.getUserId());

        BookingResponse response = bookingService.createBooking(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Get booking by ID
     */
    @GetMapping("/{id}")
    @Operation(summary = "Get booking by ID", description = "Retrieves booking details by booking ID")
    public ResponseEntity<BookingResponse> getBookingById(@PathVariable UUID id) {
        log.info("Received request to get booking: {}", id);

        BookingResponse response = bookingService.getBookingById(id);

        return ResponseEntity.ok(response);
    }

    /**
     * Get booking by reference
     */
    @GetMapping("/reference/{reference}")
    @Operation(summary = "Get booking by reference", description = "Retrieves booking details by booking reference code")
    public ResponseEntity<BookingResponse> getBookingByReference(@PathVariable String reference) {
        log.info("Received request to get booking by reference: {}", reference);

        BookingResponse response = bookingService.getBookingByReference(reference);

        return ResponseEntity.ok(response);
    }

    /**
     * Get booking details with state history
     */
    @GetMapping("/{id}/details")
    @Operation(summary = "Get booking details", description = "Retrieves detailed booking information including state history")
    public ResponseEntity<BookingDetailsDto> getBookingDetails(@PathVariable UUID id) {
        log.info("Received request to get booking details: {}", id);

        BookingDetailsDto response = bookingService.getBookingDetails(id);

        return ResponseEntity.ok(response);
    }

    /**
     * Get current user's bookings
     */
    @GetMapping("/my-bookings")
    @Operation(summary = "Get user bookings", description = "Retrieves all bookings for the current user")
    public ResponseEntity<List<BookingResponse>> getMyBookings(
        @RequestParam(name = "userId") String userId
    ) {
        log.info("Received request to get bookings for user: {}", userId);

        List<BookingResponse> response = bookingService.getUserBookings(userId);

        return ResponseEntity.ok(response);
    }

    /**
     * Cancel booking
     */
    @PutMapping("/{id}/cancel")
    @Operation(summary = "Cancel booking", description = "Cancels an existing booking and processes refund if applicable")
    public ResponseEntity<BookingResponse> cancelBooking(
        @PathVariable UUID id,
        @Valid @RequestBody CancelBookingRequest request
    ) {
        log.info("Received request to cancel booking: {}", id);

        BookingResponse response = bookingService.cancelBooking(id, request);

        return ResponseEntity.ok(response);
    }

    /**
     * Get booking state history
     */
    @GetMapping("/{id}/history")
    @Operation(summary = "Get booking history", description = "Retrieves state transition history for a booking")
    public ResponseEntity<List<BookingDetailsDto.StateHistoryDto>> getBookingHistory(@PathVariable UUID id) {
        log.info("Received request to get booking history: {}", id);

        List<BookingDetailsDto.StateHistoryDto> response = bookingService.getBookingHistory(id);

        return ResponseEntity.ok(response);
    }

    /**
     * Health check endpoint
     */
    @GetMapping("/health")
    @Operation(summary = "Health check", description = "Check if the booking service is running")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Booking service is running");
    }
}
