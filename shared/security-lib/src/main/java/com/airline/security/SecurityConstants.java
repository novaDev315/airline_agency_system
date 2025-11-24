package com.airline.security;

/**
 * Security-related constants used across the application.
 */
public final class SecurityConstants {

    private SecurityConstants() {
        // Utility class, prevent instantiation
    }

    // ============================================================
    // JWT Token Configuration
    // ============================================================

    /**
     * Default access token expiration time in milliseconds (15 minutes).
     */
    public static final long ACCESS_TOKEN_EXPIRATION_MS = 15 * 60 * 1000L;

    /**
     * Default refresh token expiration time in milliseconds (7 days).
     */
    public static final long REFRESH_TOKEN_EXPIRATION_MS = 7 * 24 * 60 * 60 * 1000L;

    /**
     * Remember me token expiration time in milliseconds (30 days).
     */
    public static final long REMEMBER_ME_EXPIRATION_MS = 30 * 24 * 60 * 60 * 1000L;

    // ============================================================
    // HTTP Headers
    // ============================================================

    /**
     * Authorization header name.
     */
    public static final String AUTHORIZATION_HEADER = "Authorization";

    /**
     * Bearer token prefix.
     */
    public static final String BEARER_PREFIX = "Bearer ";

    /**
     * Refresh token header name.
     */
    public static final String REFRESH_TOKEN_HEADER = "X-Refresh-Token";

    /**
     * Request ID header for tracing.
     */
    public static final String REQUEST_ID_HEADER = "X-Request-ID";

    /**
     * Correlation ID header for distributed tracing.
     */
    public static final String CORRELATION_ID_HEADER = "X-Correlation-ID";

    /**
     * User ID header for internal service communication.
     */
    public static final String USER_ID_HEADER = "X-User-ID";

    /**
     * User roles header for internal service communication.
     */
    public static final String USER_ROLES_HEADER = "X-User-Roles";

    // ============================================================
    // JWT Claims
    // ============================================================

    /**
     * JWT claim for user ID.
     */
    public static final String CLAIM_USER_ID = "userId";

    /**
     * JWT claim for user email.
     */
    public static final String CLAIM_EMAIL = "email";

    /**
     * JWT claim for user roles.
     */
    public static final String CLAIM_ROLES = "roles";

    /**
     * JWT claim for token type (access/refresh).
     */
    public static final String CLAIM_TOKEN_TYPE = "tokenType";

    /**
     * JWT claim for user's full name.
     */
    public static final String CLAIM_FULL_NAME = "fullName";

    /**
     * JWT claim for session ID.
     */
    public static final String CLAIM_SESSION_ID = "sessionId";

    // ============================================================
    // Token Types
    // ============================================================

    /**
     * Access token type identifier.
     */
    public static final String TOKEN_TYPE_ACCESS = "ACCESS";

    /**
     * Refresh token type identifier.
     */
    public static final String TOKEN_TYPE_REFRESH = "REFRESH";

    // ============================================================
    // Role Prefixes
    // ============================================================

    /**
     * Spring Security role prefix.
     */
    public static final String ROLE_PREFIX = "ROLE_";

    // ============================================================
    // User Roles
    // ============================================================

    /**
     * Customer role.
     */
    public static final String ROLE_CUSTOMER = "CUSTOMER";

    /**
     * Travel agent role.
     */
    public static final String ROLE_AGENT = "AGENT";

    /**
     * Administrator role.
     */
    public static final String ROLE_ADMIN = "ADMIN";

    /**
     * System/Service role for internal communication.
     */
    public static final String ROLE_SYSTEM = "SYSTEM";

    // ============================================================
    // Public Endpoints
    // ============================================================

    /**
     * Public endpoint patterns that don't require authentication.
     */
    public static final String[] PUBLIC_ENDPOINTS = {
            "/api/v1/auth/**",
            "/api/v1/public/**",
            "/actuator/health",
            "/actuator/info",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/v3/api-docs/**",
            "/webjars/**"
    };

    // ============================================================
    // Security Configuration
    // ============================================================

    /**
     * Minimum password length.
     */
    public static final int MIN_PASSWORD_LENGTH = 8;

    /**
     * Maximum password length.
     */
    public static final int MAX_PASSWORD_LENGTH = 128;

    /**
     * Maximum login attempts before account lockout.
     */
    public static final int MAX_LOGIN_ATTEMPTS = 5;

    /**
     * Account lockout duration in minutes.
     */
    public static final int LOCKOUT_DURATION_MINUTES = 30;

    /**
     * Password reset token expiration in minutes.
     */
    public static final int PASSWORD_RESET_TOKEN_EXPIRATION_MINUTES = 60;

    /**
     * Email verification token expiration in hours.
     */
    public static final int EMAIL_VERIFICATION_TOKEN_EXPIRATION_HOURS = 24;
}
