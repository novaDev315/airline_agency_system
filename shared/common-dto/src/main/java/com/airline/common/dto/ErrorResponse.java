package com.airline.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Error response following RFC 9457 Problem Details for HTTP APIs.
 * <p>
 * This class provides a standardized way to communicate errors across all services.
 *
 * @see <a href="https://www.rfc-editor.org/rfc/rfc9457">RFC 9457 - Problem Details for HTTP APIs</a>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponse {

    /**
     * A URI reference that identifies the problem type.
     * When dereferenced, it provides human-readable documentation.
     */
    private URI type;

    /**
     * A short, human-readable summary of the problem type.
     */
    private String title;

    /**
     * The HTTP status code for this occurrence of the problem.
     */
    private int status;

    /**
     * A human-readable explanation specific to this occurrence of the problem.
     */
    private String detail;

    /**
     * A URI reference that identifies the specific occurrence of the problem.
     */
    private URI instance;

    /**
     * Error code for programmatic handling.
     */
    private String code;

    /**
     * Timestamp when the error occurred.
     */
    @Builder.Default
    private Instant timestamp = Instant.now();

    /**
     * Request trace ID for debugging and logging correlation.
     */
    private String traceId;

    /**
     * Request path where the error occurred.
     */
    private String path;

    /**
     * List of field-level validation errors.
     */
    private List<ValidationError> errors;

    /**
     * Additional error metadata.
     */
    private Map<String, Object> metadata;

    /**
     * Creates a simple error response with status and detail.
     *
     * @param status HTTP status code
     * @param detail error detail message
     * @return an error response
     */
    public static ErrorResponse of(int status, String detail) {
        return ErrorResponse.builder()
                .status(status)
                .detail(detail)
                .timestamp(Instant.now())
                .build();
    }

    /**
     * Creates an error response with title and detail.
     *
     * @param status HTTP status code
     * @param title  error title
     * @param detail error detail message
     * @return an error response
     */
    public static ErrorResponse of(int status, String title, String detail) {
        return ErrorResponse.builder()
                .status(status)
                .title(title)
                .detail(detail)
                .timestamp(Instant.now())
                .build();
    }

    /**
     * Creates a 400 Bad Request error response.
     *
     * @param detail error detail message
     * @return a bad request error response
     */
    public static ErrorResponse badRequest(String detail) {
        return ErrorResponse.builder()
                .status(400)
                .title("Bad Request")
                .detail(detail)
                .timestamp(Instant.now())
                .build();
    }

    /**
     * Creates a 401 Unauthorized error response.
     *
     * @param detail error detail message
     * @return an unauthorized error response
     */
    public static ErrorResponse unauthorized(String detail) {
        return ErrorResponse.builder()
                .status(401)
                .title("Unauthorized")
                .detail(detail)
                .timestamp(Instant.now())
                .build();
    }

    /**
     * Creates a 403 Forbidden error response.
     *
     * @param detail error detail message
     * @return a forbidden error response
     */
    public static ErrorResponse forbidden(String detail) {
        return ErrorResponse.builder()
                .status(403)
                .title("Forbidden")
                .detail(detail)
                .timestamp(Instant.now())
                .build();
    }

    /**
     * Creates a 404 Not Found error response.
     *
     * @param detail error detail message
     * @return a not found error response
     */
    public static ErrorResponse notFound(String detail) {
        return ErrorResponse.builder()
                .status(404)
                .title("Not Found")
                .detail(detail)
                .timestamp(Instant.now())
                .build();
    }

    /**
     * Creates a 409 Conflict error response.
     *
     * @param detail error detail message
     * @return a conflict error response
     */
    public static ErrorResponse conflict(String detail) {
        return ErrorResponse.builder()
                .status(409)
                .title("Conflict")
                .detail(detail)
                .timestamp(Instant.now())
                .build();
    }

    /**
     * Creates a 422 Unprocessable Entity error response with validation errors.
     *
     * @param errors list of validation errors
     * @return an unprocessable entity error response
     */
    public static ErrorResponse validationError(List<ValidationError> errors) {
        return ErrorResponse.builder()
                .status(422)
                .title("Validation Failed")
                .detail("One or more fields have validation errors")
                .errors(errors)
                .timestamp(Instant.now())
                .build();
    }

    /**
     * Creates a 429 Too Many Requests error response.
     *
     * @param detail error detail message
     * @return a rate limit exceeded error response
     */
    public static ErrorResponse tooManyRequests(String detail) {
        return ErrorResponse.builder()
                .status(429)
                .title("Too Many Requests")
                .detail(detail)
                .timestamp(Instant.now())
                .build();
    }

    /**
     * Creates a 500 Internal Server Error response.
     *
     * @param detail error detail message
     * @return an internal server error response
     */
    public static ErrorResponse internalError(String detail) {
        return ErrorResponse.builder()
                .status(500)
                .title("Internal Server Error")
                .detail(detail)
                .timestamp(Instant.now())
                .build();
    }

    /**
     * Creates a 503 Service Unavailable error response.
     *
     * @param detail error detail message
     * @return a service unavailable error response
     */
    public static ErrorResponse serviceUnavailable(String detail) {
        return ErrorResponse.builder()
                .status(503)
                .title("Service Unavailable")
                .detail(detail)
                .timestamp(Instant.now())
                .build();
    }
}
