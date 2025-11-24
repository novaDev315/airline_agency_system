package com.airline.booking.repository;

import com.airline.booking.entity.SagaInstance;
import com.airline.booking.entity.SagaState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for SagaInstance entity
 */
@Repository
public interface SagaInstanceRepository extends JpaRepository<SagaInstance, UUID> {

    /**
     * Find saga by correlation ID (typically booking ID)
     */
    Optional<SagaInstance> findByCorrelationId(String correlationId);

    /**
     * Find sagas by type and state
     */
    List<SagaInstance> findBySagaTypeAndSagaState(String sagaType, SagaState sagaState);

    /**
     * Find in-progress sagas older than specified time (for recovery)
     */
    @Query("SELECT s FROM SagaInstance s WHERE s.sagaState = :state AND s.updatedAt < :threshold")
    List<SagaInstance> findStaleSagas(
        @Param("state") SagaState state,
        @Param("threshold") LocalDateTime threshold
    );

    /**
     * Find failed sagas that can be retried
     */
    @Query("SELECT s FROM SagaInstance s WHERE s.sagaState = :state AND s.retryCount < s.maxRetries")
    List<SagaInstance> findRetryableSagas(@Param("state") SagaState state);
}
