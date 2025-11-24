package com.airline.notification.service;

import com.airline.notification.dto.EmailRequest;
import com.airline.notification.dto.NotificationResponse;
import com.airline.notification.dto.SmsRequest;
import com.airline.notification.entity.Notification;
import com.airline.notification.entity.NotificationChannel;
import com.airline.notification.entity.NotificationStatus;
import com.airline.notification.exception.EmailSendFailedException;
import com.airline.notification.exception.SmsSendFailedException;
import com.airline.notification.repository.NotificationRepository;
import com.airline.notification.template.TemplateType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Main notification service coordinating email and SMS operations.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final EmailService emailService;
    private final SmsService smsService;
    private final TemplateService templateService;

    /**
     * Sends an email notification.
     *
     * @param request the email request
     * @return the notification response
     */
    @Transactional
    public NotificationResponse sendEmail(EmailRequest request) {
        Notification notification = createNotification(request);

        try {
            String content = prepareEmailContent(request);
            emailService.sendEmail(request.getTo(), request.getSubject(), content);

            notification.setStatus(NotificationStatus.SENT);
            notification.setDeliveredAt(LocalDateTime.now());
            log.info("Email notification sent successfully: {}", notification.getId());
        } catch (EmailSendFailedException e) {
            notification.setStatus(NotificationStatus.FAILED);
            notification.setErrorMessage(e.getMessage());
            log.error("Failed to send email notification: {}", notification.getId(), e);
        } finally {
            notification.setLastAttemptAt(LocalDateTime.now());
            notification = notificationRepository.save(notification);
        }

        return toResponse(notification);
    }

    /**
     * Sends an SMS notification.
     *
     * @param request the SMS request
     * @return the notification response
     */
    @Transactional
    public NotificationResponse sendSms(SmsRequest request) {
        Notification notification = createNotification(request);

        try {
            String message = prepareSmsContent(request);
            smsService.sendSms(request.getTo(), message);

            notification.setStatus(NotificationStatus.SENT);
            notification.setDeliveredAt(LocalDateTime.now());
            log.info("SMS notification sent successfully: {}", notification.getId());
        } catch (SmsSendFailedException e) {
            notification.setStatus(NotificationStatus.FAILED);
            notification.setErrorMessage(e.getMessage());
            log.error("Failed to send SMS notification: {}", notification.getId(), e);
        } finally {
            notification.setLastAttemptAt(LocalDateTime.now());
            notification = notificationRepository.save(notification);
        }

        return toResponse(notification);
    }

    /**
     * Retrieves a notification by ID.
     *
     * @param id the notification ID
     * @return the notification response
     */
    public NotificationResponse getNotification(UUID id) {
        Notification notification = notificationRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Notification not found: " + id));
        return toResponse(notification);
    }

    /**
     * Retrieves notifications for a user.
     *
     * @param userId the user ID
     * @param pageable pagination parameters
     * @return page of notification responses
     */
    public Page<NotificationResponse> getUserNotifications(UUID userId, Pageable pageable) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable)
            .map(this::toResponse);
    }

    /**
     * Retries a failed notification.
     *
     * @param id the notification ID
     * @return the updated notification response
     */
    @Transactional
    public NotificationResponse retryNotification(UUID id) {
        Notification notification = notificationRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Notification not found: " + id));

        if (notification.getStatus() != NotificationStatus.FAILED) {
            throw new RuntimeException("Only failed notifications can be retried");
        }

        notification.setRetryCount(notification.getRetryCount() + 1);

        try {
            if (notification.getChannel() == NotificationChannel.EMAIL) {
                emailService.sendEmail(
                    notification.getRecipient(),
                    notification.getSubject(),
                    notification.getContent()
                );
            } else if (notification.getChannel() == NotificationChannel.SMS) {
                smsService.sendSms(notification.getRecipient(), notification.getContent());
            }

            notification.setStatus(NotificationStatus.SENT);
            notification.setDeliveredAt(LocalDateTime.now());
            notification.setErrorMessage(null);
            log.info("Notification retry successful: {}", id);
        } catch (Exception e) {
            notification.setErrorMessage(e.getMessage());
            log.error("Notification retry failed: {}", id, e);
        } finally {
            notification.setLastAttemptAt(LocalDateTime.now());
            notification = notificationRepository.save(notification);
        }

        return toResponse(notification);
    }

    // Helper methods

    private Notification createNotification(EmailRequest request) {
        return Notification.builder()
            .userId(request.getUserId())
            .channel(NotificationChannel.EMAIL)
            .recipient(request.getTo())
            .subject(request.getSubject())
            .content(prepareEmailContent(request))
            .templateType(request.getTemplateType())
            .metadata(request.getMetadata())
            .status(NotificationStatus.PENDING)
            .retryCount(0)
            .build();
    }

    private Notification createNotification(SmsRequest request) {
        return Notification.builder()
            .userId(request.getUserId())
            .channel(NotificationChannel.SMS)
            .recipient(request.getTo())
            .content(prepareSmsContent(request))
            .templateType(request.getTemplateType())
            .metadata(request.getMetadata())
            .status(NotificationStatus.PENDING)
            .retryCount(0)
            .build();
    }

    private String prepareEmailContent(EmailRequest request) {
        if (request.getTemplateType() != null && request.getTemplateVariables() != null) {
            try {
                TemplateType templateType = TemplateType.valueOf(request.getTemplateType());
                return templateService.renderEmailTemplate(templateType, request.getTemplateVariables());
            } catch (IllegalArgumentException e) {
                log.warn("Invalid template type: {}, using raw content", request.getTemplateType());
            }
        }
        return request.getContent();
    }

    private String prepareSmsContent(SmsRequest request) {
        if (request.getTemplateType() != null && request.getTemplateVariables() != null) {
            return templateService.renderSmsTemplate(request.getMessage(), request.getTemplateVariables());
        }
        return request.getMessage();
    }

    private NotificationResponse toResponse(Notification notification) {
        return NotificationResponse.builder()
            .id(notification.getId())
            .userId(notification.getUserId())
            .channel(notification.getChannel())
            .recipient(notification.getRecipient())
            .subject(notification.getSubject())
            .templateType(notification.getTemplateType())
            .status(notification.getStatus())
            .retryCount(notification.getRetryCount())
            .lastAttemptAt(notification.getLastAttemptAt())
            .deliveredAt(notification.getDeliveredAt())
            .errorMessage(notification.getErrorMessage())
            .metadata(notification.getMetadata())
            .createdAt(notification.getCreatedAt())
            .updatedAt(notification.getUpdatedAt())
            .build();
    }
}
