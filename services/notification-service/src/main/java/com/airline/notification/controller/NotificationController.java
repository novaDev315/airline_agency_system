package com.airline.notification.controller;

import com.airline.notification.dto.EmailRequest;
import com.airline.notification.dto.NotificationResponse;
import com.airline.notification.dto.SmsRequest;
import com.airline.notification.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * REST controller for notification operations.
 */
@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Slf4j
public class NotificationController {

    private final NotificationService notificationService;

    /**
     * Sends an email notification.
     * Used for testing and admin operations.
     *
     * @param request the email request
     * @return the notification response
     */
    @PostMapping("/email")
    public ResponseEntity<NotificationResponse> sendEmail(@Valid @RequestBody EmailRequest request) {
        log.info("Received request to send email to: {}", request.getTo());
        NotificationResponse response = notificationService.sendEmail(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Sends an SMS notification.
     * Used for testing and admin operations.
     *
     * @param request the SMS request
     * @return the notification response
     */
    @PostMapping("/sms")
    public ResponseEntity<NotificationResponse> sendSms(@Valid @RequestBody SmsRequest request) {
        log.info("Received request to send SMS to: {}", request.getTo());
        NotificationResponse response = notificationService.sendSms(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Gets a notification by ID.
     *
     * @param id the notification ID
     * @return the notification response
     */
    @GetMapping("/{id}")
    public ResponseEntity<NotificationResponse> getNotification(@PathVariable UUID id) {
        log.info("Received request to get notification: {}", id);
        NotificationResponse response = notificationService.getNotification(id);
        return ResponseEntity.ok(response);
    }

    /**
     * Gets notifications for a user.
     *
     * @param userId the user ID
     * @param page the page number (default 0)
     * @param size the page size (default 20)
     * @return page of notification responses
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<Page<NotificationResponse>> getUserNotifications(
            @PathVariable UUID userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        log.info("Received request to get notifications for user: {}", userId);
        Pageable pageable = PageRequest.of(page, size);
        Page<NotificationResponse> notifications = notificationService.getUserNotifications(userId, pageable);
        return ResponseEntity.ok(notifications);
    }

    /**
     * Retries a failed notification.
     *
     * @param id the notification ID
     * @return the updated notification response
     */
    @PostMapping("/{id}/retry")
    public ResponseEntity<NotificationResponse> retryNotification(@PathVariable UUID id) {
        log.info("Received request to retry notification: {}", id);
        NotificationResponse response = notificationService.retryNotification(id);
        return ResponseEntity.ok(response);
    }

    /**
     * Health check endpoint.
     *
     * @return health status
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Notification service is running");
    }
}
