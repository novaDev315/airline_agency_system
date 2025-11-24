package com.airline.notification.dto;

import com.airline.notification.entity.NotificationChannel;
import com.airline.notification.entity.NotificationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * DTO for notification response.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationResponse {

    private UUID id;
    private UUID userId;
    private NotificationChannel channel;
    private String recipient;
    private String subject;
    private String templateType;
    private NotificationStatus status;
    private Integer retryCount;
    private LocalDateTime lastAttemptAt;
    private LocalDateTime deliveredAt;
    private String errorMessage;
    private Map<String, Object> metadata;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
