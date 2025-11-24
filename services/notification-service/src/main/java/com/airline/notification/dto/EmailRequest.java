package com.airline.notification.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;
import java.util.UUID;

/**
 * DTO for sending email notifications.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmailRequest {

    private UUID userId;

    @NotBlank(message = "Recipient email is required")
    @Email(message = "Invalid email format")
    private String to;

    @NotBlank(message = "Subject is required")
    @Size(max = 500, message = "Subject must not exceed 500 characters")
    private String subject;

    @NotBlank(message = "Content is required")
    private String content;

    /**
     * Template type for predefined templates (optional)
     * Examples: BOOKING_CONFIRMATION, PAYMENT_RECEIPT, PASSWORD_RESET
     */
    private String templateType;

    /**
     * Variables for template rendering
     */
    private Map<String, Object> templateVariables;

    /**
     * Additional metadata for tracking
     */
    private Map<String, Object> metadata;
}
