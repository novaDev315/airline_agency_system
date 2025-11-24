package com.airline.notification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;
import java.util.UUID;

/**
 * DTO for sending SMS notifications.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SmsRequest {

    private UUID userId;

    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^\\+?[1-9]\\d{1,14}$", message = "Invalid phone number format (use E.164 format)")
    private String to;

    @NotBlank(message = "Message is required")
    @Size(max = 1600, message = "Message must not exceed 1600 characters")
    private String message;

    /**
     * Template type for predefined templates (optional)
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
