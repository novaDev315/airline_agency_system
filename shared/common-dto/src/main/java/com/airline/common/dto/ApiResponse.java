package com.airline.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Standard API response wrapper providing consistent response format across all services.
 *
 * @param <T> the type of data payload
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

    /**
     * Indicates whether the request was successful.
     */
    private boolean success;

    /**
     * The response data payload.
     */
    private T data;

    /**
     * Error details if the request failed.
     */
    private ErrorResponse error;

    /**
     * Timestamp when the response was generated.
     */
    @Builder.Default
    private Instant timestamp = Instant.now();

    /**
     * Optional message providing additional context.
     */
    private String message;

    /**
     * Request trace ID for debugging and logging correlation.
     */
    private String traceId;

    /**
     * Creates a successful response with data.
     *
     * @param data the response data
     * @param <T>  the type of data
     * @return a successful API response
     */
    public static <T> ApiResponse<T> success(T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .data(data)
                .timestamp(Instant.now())
                .build();
    }

    /**
     * Creates a successful response with data and message.
     *
     * @param data    the response data
     * @param message additional context message
     * @param <T>     the type of data
     * @return a successful API response
     */
    public static <T> ApiResponse<T> success(T data, String message) {
        return ApiResponse.<T>builder()
                .success(true)
                .data(data)
                .message(message)
                .timestamp(Instant.now())
                .build();
    }

    /**
     * Creates an error response with error details.
     *
     * @param error the error response details
     * @param <T>   the type of data (will be null)
     * @return an error API response
     */
    public static <T> ApiResponse<T> error(ErrorResponse error) {
        return ApiResponse.<T>builder()
                .success(false)
                .error(error)
                .timestamp(Instant.now())
                .build();
    }

    /**
     * Creates an error response with a simple error message.
     *
     * @param status  HTTP status code
     * @param message error message
     * @param <T>     the type of data (will be null)
     * @return an error API response
     */
    public static <T> ApiResponse<T> error(int status, String message) {
        return ApiResponse.<T>builder()
                .success(false)
                .error(ErrorResponse.builder()
                        .status(status)
                        .detail(message)
                        .timestamp(Instant.now())
                        .build())
                .timestamp(Instant.now())
                .build();
    }
}
