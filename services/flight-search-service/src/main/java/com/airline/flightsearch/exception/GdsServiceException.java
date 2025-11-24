package com.airline.flightsearch.exception;

import lombok.Getter;

/**
 * Exception thrown when communication with a GDS (Global Distribution System) fails.
 * This includes network errors, authentication failures, rate limiting, and service unavailability.
 */
@Getter
public class GdsServiceException extends RuntimeException {

    private final String gdsProvider;
    private final String errorCode;
    private final boolean retryable;

    /**
     * Creates a new GDS service exception.
     *
     * @param message     Detailed error message
     * @param gdsProvider Name of the GDS provider (e.g., "AMADEUS", "SABRE")
     */
    public GdsServiceException(String message, String gdsProvider) {
        super(message);
        this.gdsProvider = gdsProvider;
        this.errorCode = "GDS_ERROR";
        this.retryable = true;
    }

    /**
     * Creates a new GDS service exception with error code.
     *
     * @param message     Detailed error message
     * @param gdsProvider Name of the GDS provider
     * @param errorCode   Specific error code from the GDS
     */
    public GdsServiceException(String message, String gdsProvider, String errorCode) {
        super(message);
        this.gdsProvider = gdsProvider;
        this.errorCode = errorCode;
        this.retryable = determineRetryable(errorCode);
    }

    /**
     * Creates a new GDS service exception with cause.
     *
     * @param message     Detailed error message
     * @param gdsProvider Name of the GDS provider
     * @param cause       The underlying cause
     */
    public GdsServiceException(String message, String gdsProvider, Throwable cause) {
        super(message, cause);
        this.gdsProvider = gdsProvider;
        this.errorCode = "GDS_ERROR";
        this.retryable = true;
    }

    /**
     * Creates a new GDS service exception with all parameters.
     *
     * @param message     Detailed error message
     * @param gdsProvider Name of the GDS provider
     * @param errorCode   Specific error code from the GDS
     * @param retryable   Whether the operation can be retried
     * @param cause       The underlying cause
     */
    public GdsServiceException(String message, String gdsProvider, String errorCode,
                               boolean retryable, Throwable cause) {
        super(message, cause);
        this.gdsProvider = gdsProvider;
        this.errorCode = errorCode;
        this.retryable = retryable;
    }

    /**
     * Determines if an error is retryable based on error code.
     */
    private boolean determineRetryable(String code) {
        if (code == null) {
            return true;
        }
        // Non-retryable errors
        return switch (code) {
            case "INVALID_CREDENTIALS", "UNAUTHORIZED", "INVALID_REQUEST",
                 "VALIDATION_ERROR", "BAD_REQUEST" -> false;
            default -> true;
        };
    }

    /**
     * Creates an exception for authentication failures.
     */
    public static GdsServiceException authenticationFailed(String gdsProvider) {
        return new GdsServiceException(
                "Authentication with " + gdsProvider + " failed. Check API credentials.",
                gdsProvider,
                "UNAUTHORIZED",
                false,
                null
        );
    }

    /**
     * Creates an exception for rate limiting.
     */
    public static GdsServiceException rateLimited(String gdsProvider) {
        return new GdsServiceException(
                "Rate limit exceeded for " + gdsProvider + ". Please try again later.",
                gdsProvider,
                "RATE_LIMITED",
                true,
                null
        );
    }

    /**
     * Creates an exception for service unavailability.
     */
    public static GdsServiceException serviceUnavailable(String gdsProvider) {
        return new GdsServiceException(
                gdsProvider + " service is temporarily unavailable.",
                gdsProvider,
                "SERVICE_UNAVAILABLE",
                true,
                null
        );
    }

    /**
     * Creates an exception for timeout.
     */
    public static GdsServiceException timeout(String gdsProvider) {
        return new GdsServiceException(
                "Request to " + gdsProvider + " timed out.",
                gdsProvider,
                "TIMEOUT",
                true,
                null
        );
    }

    @Override
    public String toString() {
        return String.format("GdsServiceException{provider='%s', code='%s', retryable=%s, message='%s'}",
                gdsProvider, errorCode, retryable, getMessage());
    }
}
