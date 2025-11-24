package com.airline.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents a field-level validation error.
 * <p>
 * Used to provide detailed feedback about validation failures.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ValidationError {

    /**
     * The name of the field that failed validation.
     */
    private String field;

    /**
     * The rejected value that caused the validation failure.
     */
    private Object rejectedValue;

    /**
     * A human-readable message describing the validation error.
     */
    private String message;

    /**
     * The validation constraint code (e.g., "NotNull", "Size", "Pattern").
     */
    private String code;

    /**
     * The object or class name where the field belongs.
     */
    private String object;

    /**
     * Creates a simple validation error with field and message.
     *
     * @param field   the field name
     * @param message the error message
     * @return a validation error
     */
    public static ValidationError of(String field, String message) {
        return ValidationError.builder()
                .field(field)
                .message(message)
                .build();
    }

    /**
     * Creates a validation error with field, rejected value, and message.
     *
     * @param field         the field name
     * @param rejectedValue the rejected value
     * @param message       the error message
     * @return a validation error
     */
    public static ValidationError of(String field, Object rejectedValue, String message) {
        return ValidationError.builder()
                .field(field)
                .rejectedValue(rejectedValue)
                .message(message)
                .build();
    }

    /**
     * Creates a full validation error with all details.
     *
     * @param field         the field name
     * @param rejectedValue the rejected value
     * @param message       the error message
     * @param code          the validation constraint code
     * @return a validation error
     */
    public static ValidationError of(String field, Object rejectedValue, String message, String code) {
        return ValidationError.builder()
                .field(field)
                .rejectedValue(rejectedValue)
                .message(message)
                .code(code)
                .build();
    }
}
