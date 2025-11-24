package com.airline.notification.scheduler;

import com.airline.notification.entity.Notification;
import com.airline.notification.entity.NotificationChannel;
import com.airline.notification.entity.NotificationStatus;
import com.airline.notification.repository.NotificationRepository;
import com.airline.notification.service.EmailService;
import com.airline.notification.service.SmsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Scheduler for retrying failed notifications with exponential backoff.
 */
@Component
@EnableScheduling
@RequiredArgsConstructor
@Slf4j
public class RetryScheduler {

    private final NotificationRepository notificationRepository;
    private final EmailService emailService;
    private final SmsService smsService;

    @Value("${notification.max-retry-count:5}")
    private Integer maxRetryCount;

    @Value("${notification.retry-delay-seconds:60}")
    private Integer retryDelaySeconds;

    /**
     * Retries failed notifications every minute with exponential backoff.
     * Backoff formula: 2^retryCount * retryDelaySeconds
     */
    @Scheduled(fixedDelayString = "${notification.retry-delay-seconds:60}000")
    @Transactional
    public void retryFailedNotifications() {
        log.debug("Running retry scheduler for failed notifications");

        List<Notification> failedNotifications = notificationRepository
            .findByStatusAndRetryCountLessThan(NotificationStatus.FAILED, maxRetryCount);

        int retryCount = 0;
        int successCount = 0;
        int failedCount = 0;

        for (Notification notification : failedNotifications) {
            if (shouldRetry(notification)) {
                retryCount++;
                boolean success = retryNotification(notification);
                if (success) {
                    successCount++;
                } else {
                    failedCount++;
                }
            }
        }

        if (retryCount > 0) {
            log.info("Retry scheduler completed: attempted={}, succeeded={}, failed={}",
                retryCount, successCount, failedCount);
        }

        // Move permanently failed notifications to dead letter queue
        moveToDeadLetterQueue();
    }

    /**
     * Determines if a notification should be retried based on exponential backoff.
     *
     * @param notification the notification to check
     * @return true if notification should be retried
     */
    private boolean shouldRetry(Notification notification) {
        if (notification.getLastAttemptAt() == null) {
            return true;
        }

        // Calculate exponential backoff: 2^retryCount * retryDelaySeconds
        long backoffSeconds = (long) Math.pow(2, notification.getRetryCount()) * retryDelaySeconds;
        LocalDateTime nextRetryTime = notification.getLastAttemptAt().plusSeconds(backoffSeconds);

        return LocalDateTime.now().isAfter(nextRetryTime);
    }

    /**
     * Retries sending a notification.
     *
     * @param notification the notification to retry
     * @return true if retry was successful
     */
    private boolean retryNotification(Notification notification) {
        log.info("Retrying notification: id={}, channel={}, retryCount={}",
            notification.getId(), notification.getChannel(), notification.getRetryCount());

        notification.setRetryCount(notification.getRetryCount() + 1);
        notification.setLastAttemptAt(LocalDateTime.now());

        try {
            if (notification.getChannel() == NotificationChannel.EMAIL) {
                emailService.sendEmail(
                    notification.getRecipient(),
                    notification.getSubject(),
                    notification.getContent()
                );
            } else if (notification.getChannel() == NotificationChannel.SMS) {
                smsService.sendSms(
                    notification.getRecipient(),
                    notification.getContent()
                );
            }

            notification.setStatus(NotificationStatus.SENT);
            notification.setDeliveredAt(LocalDateTime.now());
            notification.setErrorMessage(null);
            notificationRepository.save(notification);

            log.info("Notification retry successful: id={}", notification.getId());
            return true;
        } catch (Exception e) {
            notification.setErrorMessage(e.getMessage());
            notificationRepository.save(notification);

            log.error("Notification retry failed: id={}, attempt={}",
                notification.getId(), notification.getRetryCount(), e);
            return false;
        }
    }

    /**
     * Moves notifications that have exceeded max retry count to dead letter queue.
     */
    @Transactional
    public void moveToDeadLetterQueue() {
        List<Notification> deadLetterNotifications = notificationRepository
            .findByStatusAndRetryCountGreaterThanEqual(NotificationStatus.FAILED, maxRetryCount);

        if (!deadLetterNotifications.isEmpty()) {
            log.warn("Moving {} notifications to dead letter queue", deadLetterNotifications.size());

            for (Notification notification : deadLetterNotifications) {
                notification.setStatus(NotificationStatus.DEAD_LETTER);
                notification.setUpdatedAt(LocalDateTime.now());
                notificationRepository.save(notification);

                log.warn("Notification moved to DLQ: id={}, channel={}, recipient={}, error={}",
                    notification.getId(),
                    notification.getChannel(),
                    notification.getRecipient(),
                    notification.getErrorMessage());
            }
        }
    }

    /**
     * Provides metrics on notification retry status.
     * Runs every 5 minutes.
     */
    @Scheduled(fixedRate = 300000)
    public void logRetryMetrics() {
        Long pendingCount = notificationRepository.countByStatus(NotificationStatus.PENDING);
        Long failedCount = notificationRepository.countByStatus(NotificationStatus.FAILED);
        Long deadLetterCount = notificationRepository.countByStatus(NotificationStatus.DEAD_LETTER);
        Long sentCount = notificationRepository.countByStatus(NotificationStatus.SENT);

        log.info("Notification metrics: pending={}, failed={}, deadLetter={}, sent={}",
            pendingCount, failedCount, deadLetterCount, sentCount);
    }
}
