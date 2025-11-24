package com.airline.booking.saga;

import com.airline.booking.entity.BookingStateHistory;
import com.airline.booking.entity.BookingStatus;
import com.airline.booking.kafka.BookingEventProducer;
import com.airline.booking.kafka.event.PaymentRequestEvent;
import com.airline.booking.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Saga step: Request payment processing
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RequestPaymentStep implements SagaStep<BookingSagaContext> {

    private final BookingRepository bookingRepository;
    private final BookingEventProducer eventProducer;

    @Override
    public BookingSagaContext execute(BookingSagaContext context) throws Exception {
        log.info("Executing RequestPaymentStep for booking: {}",
            context.getBooking().getBookingReference());

        try {
            var booking = context.getBooking();

            // Update booking status to PAYMENT_PENDING
            booking.setBookingStatus(BookingStatus.PAYMENT_PENDING);

            BookingStateHistory stateHistory = BookingStateHistory.builder()
                .fromStatus(BookingStatus.PASSENGER_DETAILS)
                .toStatus(BookingStatus.PAYMENT_PENDING)
                .reason("Payment request initiated")
                .triggeredBy("SYSTEM")
                .build();
            booking.addStateHistory(stateHistory);

            bookingRepository.save(booking);

            // Publish payment request event
            PaymentRequestEvent event = PaymentRequestEvent.builder()
                .bookingId(booking.getId())
                .bookingReference(booking.getBookingReference())
                .userId(booking.getUserId())
                .paymentMethodId(booking.getPaymentMethodId())
                .amount(booking.getTotalAmount())
                .currency(booking.getCurrency())
                .description("Flight booking - " + booking.getBookingReference())
                .timestamp(LocalDateTime.now())
                .build();

            eventProducer.publishPaymentRequest(event);
            context.setPaymentRequested(true);

            log.info("Payment request published for booking: {}", booking.getBookingReference());
            return context;

        } catch (Exception e) {
            log.error("Failed to request payment for booking: {}",
                context.getBooking().getBookingReference(), e);
            throw e;
        }
    }

    @Override
    public BookingSagaContext compensate(BookingSagaContext context) {
        log.info("Compensating RequestPaymentStep for booking: {}",
            context.getBooking().getBookingReference());

        // If payment was requested but not authorized, no compensation needed
        // The payment service will handle expiration of pending payments
        // If payment was authorized, the payment service will handle refunds

        if (context.isPaymentAuthorized()) {
            log.info("Payment was authorized, refund will be handled by payment service");
            // The payment service will process refund based on BookingCancelledEvent
        }

        return context;
    }

    @Override
    public String getStepName() {
        return "RequestPayment";
    }
}
