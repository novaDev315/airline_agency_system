package com.airline.user.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response DTO for successful login containing JWT tokens.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class LoginResponse {

    /**
     * JWT access token for authenticating API requests.
     * Short-lived token (typically 15 minutes).
     */
    private String accessToken;

    /**
     * JWT refresh token for obtaining new access tokens.
     * Long-lived token (typically 30 days).
     */
    private String refreshToken;

    /**
     * Token type (always "Bearer").
     */
    @Builder.Default
    private String tokenType = "Bearer";

    /**
     * Access token expiration time in seconds.
     */
    private long expiresIn;

    /**
     * Refresh token expiration time in seconds.
     */
    private long refreshExpiresIn;

    /**
     * Basic user information for the authenticated user.
     */
    private UserDto user;
}
