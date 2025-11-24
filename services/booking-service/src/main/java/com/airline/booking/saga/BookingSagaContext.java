package com.airline.booking.saga;

import com.airline.booking.dto.CreateBookingRequest;
import com.airline.booking.entity.Booking;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

/**
 * Context for booking saga execution
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingSagaContext {

    /**
     * Original booking request
     */
    private CreateBookingRequest request;

    /**
     * Created booking entity
     */
    private Booking booking;

    /**
     * Flight reservation confirmation
     */
    private boolean flightReserved;

    /**
     * Flight reservation ID for compensation
     */
    private String flightReservationId;

    /**
     * Payment request sent
     */
    private boolean paymentRequested;

    /**
     * Payment authorization status
     */
    private boolean paymentAuthorized;

    /**
     * Payment intent ID
     */
    private String paymentIntentId;

    /**
     * Saga execution state
     */
    @Builder.Default
    private SagaExecutionState state = SagaExecutionState.STARTED;

    /**
     * Error information if saga fails
     */
    private String errorMessage;

    /**
     * Additional metadata
     */
    @Builder.Default
    private Map<String, Object> metadata = new HashMap<>();

    public enum SagaExecutionState {
        STARTED,
        IN_PROGRESS,
        COMPENSATING,
        COMPLETED,
        FAILED
    }
}
