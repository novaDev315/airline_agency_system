package com.airline.booking.entity;

/**
 * Saga execution state
 */
public enum SagaState {
    /**
     * Saga has been initiated
     */
    STARTED,

    /**
     * Saga is executing forward steps
     */
    IN_PROGRESS,

    /**
     * Saga is executing compensating transactions
     */
    COMPENSATING,

    /**
     * Saga completed successfully
     */
    COMPLETED,

    /**
     * Saga failed and compensation completed
     */
    FAILED,

    /**
     * Saga compensation failed - manual intervention required
     */
    COMPENSATION_FAILED
}
