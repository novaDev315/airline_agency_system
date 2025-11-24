package com.airline.notification.repository;

import com.airline.notification.entity.Notification;
import com.airline.notification.entity.NotificationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Repository for Notification entity operations.
 */
@Repository
public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    /**
     * Find notifications by user ID with pagination.
     */
    Page<Notification> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    /**
     * Find notifications by status.
     */
    List<Notification> findByStatus(NotificationStatus status);

    /**
     * Find failed notifications eligible for retry.
     *
     * @param status the notification status (typically FAILED)
     * @param maxRetryCount maximum retry attempts
     * @return list of notifications to retry
     */
    List<Notification> findByStatusAndRetryCountLessThan(
        NotificationStatus status,
        Integer maxRetryCount
    );

    /**
     * Find failed notifications that need to be moved to dead letter queue.
     *
     * @param status the notification status (typically FAILED)
     * @param maxRetryCount maximum retry attempts
     * @return list of notifications for dead letter queue
     */
    List<Notification> findByStatusAndRetryCountGreaterThanEqual(
        NotificationStatus status,
        Integer maxRetryCount
    );

    /**
     * Find notifications created within a date range.
     */
    @Query("SELECT n FROM Notification n WHERE n.createdAt BETWEEN :startDate AND :endDate ORDER BY n.createdAt DESC")
    List<Notification> findByDateRange(
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate
    );

    /**
     * Count notifications by status for monitoring.
     */
    Long countByStatus(NotificationStatus status);

    /**
     * Find notifications that should be retried based on exponential backoff.
     *
     * @param status the notification status
     * @param maxRetryCount maximum retry attempts
     * @param cutoffTime time before which notifications should be retried
     * @return list of notifications to retry
     */
    @Query("SELECT n FROM Notification n WHERE n.status = :status " +
           "AND n.retryCount < :maxRetryCount " +
           "AND n.lastAttemptAt < :cutoffTime " +
           "ORDER BY n.lastAttemptAt ASC")
    List<Notification> findRetryableNotifications(
        @Param("status") NotificationStatus status,
        @Param("maxRetryCount") Integer maxRetryCount,
        @Param("cutoffTime") LocalDateTime cutoffTime
    );
}
