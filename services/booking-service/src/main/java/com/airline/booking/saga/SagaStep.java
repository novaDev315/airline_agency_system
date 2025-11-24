package com.airline.booking.saga;

/**
 * Interface for Saga steps
 * Each step must implement forward execution and compensating transaction
 *
 * @param <T> The context type for this saga step
 */
public interface SagaStep<T> {

    /**
     * Execute the forward transaction
     *
     * @param context The saga context
     * @return Updated context after execution
     * @throws Exception if execution fails
     */
    T execute(T context) throws Exception;

    /**
     * Execute the compensating transaction (rollback)
     *
     * @param context The saga context
     * @return Updated context after compensation
     */
    T compensate(T context);

    /**
     * Get the step name for logging and tracking
     *
     * @return Step name
     */
    String getStepName();
}
