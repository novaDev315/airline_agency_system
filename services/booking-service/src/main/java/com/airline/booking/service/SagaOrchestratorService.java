package com.airline.booking.service;

import com.airline.booking.dto.CreateBookingRequest;
import com.airline.booking.entity.*;
import com.airline.booking.kafka.BookingEventProducer;
import com.airline.booking.kafka.event.BookingCancelledEvent;
import com.airline.booking.kafka.event.PaymentAuthorizedEvent;
import com.airline.booking.kafka.event.PaymentFailedEvent;
import com.airline.booking.repository.BookingRepository;
import com.airline.booking.repository.SagaInstanceRepository;
import com.airline.booking.saga.BookingSaga;
import com.airline.booking.saga.BookingSagaContext;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Service for orchestrating booking sagas
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SagaOrchestratorService {

    private final BookingSaga bookingSaga;
    private final SagaInstanceRepository sagaInstanceRepository;
    private final BookingRepository bookingRepository;
    private final BookingStateService bookingStateService;
    private final BookingEventProducer eventProducer;
    private final ObjectMapper objectMapper;

    /**
     * Start booking saga
     */
    @Transactional
    public BookingSagaContext startBookingSaga(CreateBookingRequest request) {
        log.info("Starting booking saga for user: {}", request.getUserId());

        // Create saga context
        BookingSagaContext context = BookingSagaContext.builder()
            .request(request)
            .state(BookingSagaContext.SagaExecutionState.STARTED)
            .build();

        try {
            // Execute saga (steps 1-3)
            context = bookingSaga.executeSaga(context);

            // Create saga instance for tracking
            SagaInstance sagaInstance = SagaInstance.builder()
                .sagaType("BOOKING_SAGA")
                .correlationId(context.getBooking().getId().toString())
                .sagaState(SagaState.IN_PROGRESS)
                .currentStep("RequestPayment")
                .payload(serializeContext(context))
                .build();

            sagaInstanceRepository.save(sagaInstance);

            log.info("Booking saga started successfully for booking: {}",
                context.getBooking().getBookingReference());

            return context;

        } catch (Exception e) {
            log.error("Failed to start booking saga", e);

            // Create failed saga instance
            if (context.getBooking() != null) {
                SagaInstance sagaInstance = SagaInstance.builder()
                    .sagaType("BOOKING_SAGA")
                    .correlationId(context.getBooking().getId().toString())
                    .sagaState(SagaState.FAILED)
                    .currentStep("Unknown")
                    .payload(serializeContext(context))
                    .errorMessage(e.getMessage())
                    .build();

                sagaInstanceRepository.save(sagaInstance);
            }

            throw e;
        }
    }

    /**
     * Handle payment authorized event
     */
    @Transactional
    public void handlePaymentAuthorized(PaymentAuthorizedEvent event) {
        log.info("Handling payment authorized for booking: {}", event.getBookingId());

        try {
            // Find saga instance
            SagaInstance sagaInstance = sagaInstanceRepository
                .findByCorrelationId(event.getBookingId().toString())
                .orElseThrow(() -> new IllegalArgumentException(
                    "Saga instance not found for booking: " + event.getBookingId()));

            // Find booking
            Booking booking = bookingRepository.findById(event.getBookingId())
                .orElseThrow(() -> new IllegalArgumentException(
                    "Booking not found: " + event.getBookingId()));

            // Update booking with payment info
            booking.setPaymentIntentId(event.getPaymentIntentId());

            // Transition to PAYMENT_AUTHORIZED
            bookingStateService.transitionState(
                booking,
                BookingStatus.PAYMENT_AUTHORIZED,
                "Payment authorized",
                "PAYMENT_SERVICE"
            );

            // Create context for completion
            BookingSagaContext context = BookingSagaContext.builder()
                .booking(booking)
                .paymentAuthorized(true)
                .paymentIntentId(event.getPaymentIntentId())
                .build();

            // Complete saga (step 4: confirm booking)
            context = bookingSaga.completeSaga(context);

            // Update saga instance
            sagaInstance.setSagaState(SagaState.COMPLETED);
            sagaInstance.setCurrentStep("ConfirmBooking");
            sagaInstance.setCompletedAt(LocalDateTime.now());
            sagaInstance.setPayload(serializeContext(context));
            sagaInstanceRepository.save(sagaInstance);

            log.info("Payment authorized and booking confirmed: {}",
                booking.getBookingReference());

        } catch (Exception e) {
            log.error("Failed to handle payment authorized event", e);
            // Update saga instance to failed state
            updateSagaToFailed(event.getBookingId().toString(), e.getMessage());
            throw e;
        }
    }

    /**
     * Handle payment failed event
     */
    @Transactional
    public void handlePaymentFailed(PaymentFailedEvent event) {
        log.info("Handling payment failed for booking: {}", event.getBookingId());

        try {
            // Find saga instance
            SagaInstance sagaInstance = sagaInstanceRepository
                .findByCorrelationId(event.getBookingId().toString())
                .orElseThrow(() -> new IllegalArgumentException(
                    "Saga instance not found for booking: " + event.getBookingId()));

            // Find booking
            Booking booking = bookingRepository.findById(event.getBookingId())
                .orElseThrow(() -> new IllegalArgumentException(
                    "Booking not found: " + event.getBookingId()));

            // Start compensation
            sagaInstance.setSagaState(SagaState.COMPENSATING);
            sagaInstanceRepository.save(sagaInstance);

            // Cancel booking
            bookingStateService.transitionState(
                booking,
                BookingStatus.CANCELLED,
                "Payment failed: " + event.getReason(),
                "PAYMENT_SERVICE"
            );

            // Publish booking cancelled event
            BookingCancelledEvent cancelledEvent = BookingCancelledEvent.builder()
                .bookingId(booking.getId())
                .bookingReference(booking.getBookingReference())
                .userId(booking.getUserId())
                .flightId(booking.getFlightId())
                .reason("Payment failed: " + event.getReason())
                .cancelledBy("SYSTEM")
                .refundRequested(false)
                .timestamp(LocalDateTime.now())
                .build();

            eventProducer.publishBookingCancelled(cancelledEvent);

            // Update saga instance to failed
            sagaInstance.setSagaState(SagaState.FAILED);
            sagaInstance.setErrorMessage("Payment failed: " + event.getReason());
            sagaInstance.setCompletedAt(LocalDateTime.now());
            sagaInstanceRepository.save(sagaInstance);

            log.info("Payment failed and booking cancelled: {}",
                booking.getBookingReference());

        } catch (Exception e) {
            log.error("Failed to handle payment failed event", e);
            updateSagaToFailed(event.getBookingId().toString(), e.getMessage());
            throw e;
        }
    }

    /**
     * Update saga instance to failed state
     */
    private void updateSagaToFailed(String correlationId, String errorMessage) {
        sagaInstanceRepository.findByCorrelationId(correlationId)
            .ifPresent(sagaInstance -> {
                sagaInstance.setSagaState(SagaState.FAILED);
                sagaInstance.setErrorMessage(errorMessage);
                sagaInstance.setCompletedAt(LocalDateTime.now());
                sagaInstanceRepository.save(sagaInstance);
            });
    }

    /**
     * Serialize saga context to JSON
     */
    private String serializeContext(BookingSagaContext context) {
        try {
            return objectMapper.writeValueAsString(context);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize saga context", e);
            return "{}";
        }
    }
}
