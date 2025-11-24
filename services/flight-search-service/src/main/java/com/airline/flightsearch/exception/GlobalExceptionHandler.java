package com.airline.flightsearch.exception;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import jakarta.validation.ConstraintViolationException;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Global exception handler for the Flight Search Service.
 * Provides consistent error responses following RFC 9457 Problem Details format.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Handles GDS service exceptions.
     */
    @ExceptionHandler(GdsServiceException.class)
    public ResponseEntity<ErrorResponse> handleGdsServiceException(
            GdsServiceException ex, WebRequest request) {

        log.error("GDS service error: provider={}, code={}, message={}",
                ex.getGdsProvider(), ex.getErrorCode(), ex.getMessage(), ex);

        HttpStatus status = ex.isRetryable() ?
                HttpStatus.SERVICE_UNAVAILABLE : HttpStatus.BAD_GATEWAY;

        ErrorResponse error = ErrorResponse.builder()
                .status(status.value())
                .error(status.getReasonPhrase())
                .message("External flight search service error")
                .detail(ex.getMessage())
                .path(extractPath(request))
                .traceId(generateTraceId())
                .errorCode(ex.getErrorCode())
                .retryable(ex.isRetryable())
                .build();

        return ResponseEntity.status(status).body(error);
    }

    /**
     * Handles flight not found exceptions.
     */
    @ExceptionHandler(FlightNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleFlightNotFoundException(
            FlightNotFoundException ex, WebRequest request) {

        log.warn("Flight not found: offerId={}, searchId={}",
                ex.getOfferId(), ex.getSearchId());

        ErrorResponse error = ErrorResponse.builder()
                .status(HttpStatus.NOT_FOUND.value())
                .error(HttpStatus.NOT_FOUND.getReasonPhrase())
                .message("Flight offer not found")
                .detail(ex.getMessage())
                .path(extractPath(request))
                .traceId(generateTraceId())
                .errorCode("FLIGHT_NOT_FOUND")
                .retryable(false)
                .build();

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    /**
     * Handles circuit breaker open exceptions.
     */
    @ExceptionHandler(CallNotPermittedException.class)
    public ResponseEntity<ErrorResponse> handleCircuitBreakerOpen(
            CallNotPermittedException ex, WebRequest request) {

        log.warn("Circuit breaker open: {}", ex.getMessage());

        ErrorResponse error = ErrorResponse.builder()
                .status(HttpStatus.SERVICE_UNAVAILABLE.value())
                .error(HttpStatus.SERVICE_UNAVAILABLE.getReasonPhrase())
                .message("Flight search service temporarily unavailable")
                .detail("The service is experiencing high error rates. Please try again in a few moments.")
                .path(extractPath(request))
                .traceId(generateTraceId())
                .errorCode("CIRCUIT_BREAKER_OPEN")
                .retryable(true)
                .retryAfterSeconds(30)
                .build();

        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .header("Retry-After", "30")
                .body(error);
    }

    /**
     * Handles validation exceptions from @Valid annotations.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationException(
            MethodArgumentNotValidException ex, WebRequest request) {

        List<ValidationError> validationErrors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(fieldError -> ValidationError.builder()
                        .field(fieldError.getField())
                        .message(fieldError.getDefaultMessage())
                        .rejectedValue(String.valueOf(fieldError.getRejectedValue()))
                        .build())
                .collect(Collectors.toList());

        log.warn("Validation error: {} violations", validationErrors.size());

        ErrorResponse error = ErrorResponse.builder()
                .status(HttpStatus.BAD_REQUEST.value())
                .error(HttpStatus.BAD_REQUEST.getReasonPhrase())
                .message("Validation failed")
                .detail("One or more request parameters are invalid")
                .path(extractPath(request))
                .traceId(generateTraceId())
                .errorCode("VALIDATION_ERROR")
                .retryable(false)
                .validationErrors(validationErrors)
                .build();

        return ResponseEntity.badRequest().body(error);
    }

    /**
     * Handles constraint violation exceptions.
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(
            ConstraintViolationException ex, WebRequest request) {

        List<ValidationError> validationErrors = ex.getConstraintViolations()
                .stream()
                .map(violation -> ValidationError.builder()
                        .field(violation.getPropertyPath().toString())
                        .message(violation.getMessage())
                        .rejectedValue(String.valueOf(violation.getInvalidValue()))
                        .build())
                .collect(Collectors.toList());

        log.warn("Constraint violation: {} violations", validationErrors.size());

        ErrorResponse error = ErrorResponse.builder()
                .status(HttpStatus.BAD_REQUEST.value())
                .error(HttpStatus.BAD_REQUEST.getReasonPhrase())
                .message("Constraint violation")
                .detail("One or more constraints were violated")
                .path(extractPath(request))
                .traceId(generateTraceId())
                .errorCode("CONSTRAINT_VIOLATION")
                .retryable(false)
                .validationErrors(validationErrors)
                .build();

        return ResponseEntity.badRequest().body(error);
    }

    /**
     * Handles all other unexpected exceptions.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(
            Exception ex, WebRequest request) {

        log.error("Unexpected error occurred", ex);

        ErrorResponse error = ErrorResponse.builder()
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .error(HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase())
                .message("An unexpected error occurred")
                .detail("Please contact support if the problem persists")
                .path(extractPath(request))
                .traceId(generateTraceId())
                .errorCode("INTERNAL_ERROR")
                .retryable(true)
                .build();

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }

    private String extractPath(WebRequest request) {
        return request.getDescription(false).replace("uri=", "");
    }

    private String generateTraceId() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    /**
     * Standard error response format (RFC 9457 inspired).
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ErrorResponse {

        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        @Builder.Default
        private LocalDateTime timestamp = LocalDateTime.now();

        private int status;
        private String error;
        private String message;
        private String detail;
        private String path;
        private String traceId;
        private String errorCode;
        private boolean retryable;
        private Integer retryAfterSeconds;
        private List<ValidationError> validationErrors;
    }

    /**
     * Validation error detail.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ValidationError {
        private String field;
        private String message;
        private String rejectedValue;
    }
}
