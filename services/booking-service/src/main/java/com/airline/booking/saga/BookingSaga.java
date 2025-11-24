package com.airline.booking.saga;

import com.airline.booking.exception.SagaExecutionException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Booking Saga orchestrator
 * Implements choreography-based saga pattern for distributed transactions
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class BookingSaga {

    private final CreateBookingStep createBookingStep;
    private final ReserveFlightStep reserveFlightStep;
    private final RequestPaymentStep requestPaymentStep;
    private final ConfirmBookingStep confirmBookingStep;

    /**
     * Execute the booking saga
     * Steps:
     * 1. Create booking record
     * 2. Reserve flight seats
     * 3. Request payment (async - waits for payment event)
     *
     * Note: Step 4 (Confirm booking) is executed separately when payment is authorized
     */
    public BookingSagaContext executeSaga(BookingSagaContext context) {
        log.info("Starting booking saga for user: {}", context.getRequest().getUserId());

        List<SagaStep<BookingSagaContext>> completedSteps = new ArrayList<>();

        try {
            // Step 1: Create booking
            context = createBookingStep.execute(context);
            completedSteps.add(createBookingStep);
            log.info("Saga step completed: {}", createBookingStep.getStepName());

            // Step 2: Reserve flight
            context = reserveFlightStep.execute(context);
            completedSteps.add(reserveFlightStep);
            log.info("Saga step completed: {}", reserveFlightStep.getStepName());

            // Step 3: Request payment (async)
            context = requestPaymentStep.execute(context);
            completedSteps.add(requestPaymentStep);
            log.info("Saga step completed: {}", requestPaymentStep.getStepName());

            // At this point, saga waits for payment authorization event
            context.setState(BookingSagaContext.SagaExecutionState.IN_PROGRESS);
            log.info("Booking saga in progress, waiting for payment authorization");

            return context;

        } catch (Exception e) {
            log.error("Saga execution failed, starting compensation", e);
            context.setState(BookingSagaContext.SagaExecutionState.COMPENSATING);
            context.setErrorMessage(e.getMessage());

            // Execute compensation in reverse order
            compensate(completedSteps, context);

            context.setState(BookingSagaContext.SagaExecutionState.FAILED);
            throw new SagaExecutionException(
                "Booking saga failed: " + e.getMessage(),
                context.getBooking() != null ? context.getBooking().getId().toString() : "unknown",
                completedSteps.isEmpty() ? "initialization" : completedSteps.get(completedSteps.size() - 1).getStepName(),
                e
            );
        }
    }

    /**
     * Complete the saga after payment authorization
     * Step 4: Confirm booking and issue tickets
     */
    public BookingSagaContext completeSaga(BookingSagaContext context) {
        log.info("Completing booking saga for booking: {}",
            context.getBooking().getBookingReference());

        List<SagaStep<BookingSagaContext>> completedSteps = new ArrayList<>();

        try {
            // Step 4: Confirm booking
            context = confirmBookingStep.execute(context);
            completedSteps.add(confirmBookingStep);
            log.info("Saga step completed: {}", confirmBookingStep.getStepName());

            context.setState(BookingSagaContext.SagaExecutionState.COMPLETED);
            log.info("Booking saga completed successfully: {}",
                context.getBooking().getBookingReference());

            return context;

        } catch (Exception e) {
            log.error("Saga completion failed, starting compensation", e);
            context.setState(BookingSagaContext.SagaExecutionState.COMPENSATING);
            context.setErrorMessage(e.getMessage());

            // Execute compensation
            compensate(completedSteps, context);

            context.setState(BookingSagaContext.SagaExecutionState.FAILED);
            throw new SagaExecutionException(
                "Booking saga completion failed: " + e.getMessage(),
                context.getBooking().getId().toString(),
                confirmBookingStep.getStepName(),
                e
            );
        }
    }

    /**
     * Execute compensating transactions in reverse order
     */
    private void compensate(List<SagaStep<BookingSagaContext>> completedSteps, BookingSagaContext context) {
        log.info("Starting compensation for {} completed steps", completedSteps.size());

        // Execute compensation in reverse order
        for (int i = completedSteps.size() - 1; i >= 0; i--) {
            SagaStep<BookingSagaContext> step = completedSteps.get(i);
            try {
                log.info("Compensating step: {}", step.getStepName());
                context = step.compensate(context);
                log.info("Compensation completed for step: {}", step.getStepName());
            } catch (Exception e) {
                log.error("Compensation failed for step: {}", step.getStepName(), e);
                // Continue with other compensations even if one fails
                // In production, this should trigger alerts for manual intervention
            }
        }

        log.info("Compensation process completed");
    }
}
