package com.airline.user.service;

import com.airline.user.entity.User;
import com.airline.user.entity.UserSession;
import com.airline.user.exception.InvalidTokenException;
import com.airline.user.repository.UserSessionRepository;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.*;

/**
 * Service for JWT token generation, validation, and management.
 * Handles both access tokens and refresh tokens.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TokenService {

    private final UserSessionRepository sessionRepository;

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Value("${jwt.access-token-expiry:900000}")
    private long accessTokenExpiry; // 15 minutes default

    @Value("${jwt.refresh-token-expiry:2592000000}")
    private long refreshTokenExpiry; // 30 days default

    @Value("${jwt.issuer:airline-booking-system}")
    private String issuer;

    private SecretKey signingKey;
    private final SecureRandom secureRandom = new SecureRandom();

    @PostConstruct
    public void init() {
        byte[] keyBytes = jwtSecret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            // Pad the key if it's too short (not recommended for production)
            byte[] paddedKey = new byte[32];
            System.arraycopy(keyBytes, 0, paddedKey, 0, Math.min(keyBytes.length, 32));
            keyBytes = paddedKey;
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * Generates an access token for the given user.
     *
     * @param user the user
     * @return JWT access token
     */
    public String generateAccessToken(User user) {
        Instant now = Instant.now();
        Instant expiry = now.plusMillis(accessTokenExpiry);

        return Jwts.builder()
                .subject(user.getId().toString())
                .issuer(issuer)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .claim("email", user.getEmail())
                .claim("role", user.getRole().name())
                .claim("firstName", user.getFirstName())
                .claim("lastName", user.getLastName())
                .signWith(signingKey)
                .compact();
    }

    /**
     * Generates a refresh token and creates a session.
     *
     * @param user the user
     * @param deviceInfo device information
     * @param ipAddress client IP address
     * @param userAgent user agent string
     * @return the refresh token
     */
    @Transactional
    public String generateRefreshToken(User user, String deviceInfo, String ipAddress, String userAgent) {
        String refreshToken = generateSecureToken();
        String tokenHash = hashToken(refreshToken);
        Instant expiresAt = Instant.now().plusMillis(refreshTokenExpiry);

        UserSession session = UserSession.builder()
                .user(user)
                .refreshToken(refreshToken)
                .refreshTokenHash(tokenHash)
                .deviceInfo(deviceInfo)
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .valid(true)
                .expiresAt(expiresAt)
                .lastUsedAt(Instant.now())
                .build();

        sessionRepository.save(session);
        log.debug("Created new session for user: {}", user.getEmail());

        return refreshToken;
    }

    /**
     * Validates an access token and returns the claims.
     *
     * @param token the JWT token
     * @return the claims if valid
     * @throws InvalidTokenException if the token is invalid
     */
    public Claims validateAccessToken(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (ExpiredJwtException e) {
            throw new InvalidTokenException("Access token has expired");
        } catch (SignatureException e) {
            throw new InvalidTokenException("Invalid token signature");
        } catch (MalformedJwtException e) {
            throw new InvalidTokenException("Malformed token");
        } catch (Exception e) {
            log.warn("Token validation failed: {}", e.getMessage());
            throw new InvalidTokenException("Invalid token");
        }
    }

    /**
     * Validates a refresh token and returns the associated session.
     *
     * @param refreshToken the refresh token
     * @return the valid session
     * @throws InvalidTokenException if the token is invalid or expired
     */
    @Transactional
    public UserSession validateRefreshToken(String refreshToken) {
        String tokenHash = hashToken(refreshToken);

        UserSession session = sessionRepository.findByRefreshTokenHashAndValidTrue(tokenHash)
                .orElseThrow(() -> new InvalidTokenException("Invalid refresh token"));

        if (!session.isValidAndNotExpired()) {
            throw new InvalidTokenException("Refresh token has expired");
        }

        session.recordUsage();
        return session;
    }

    /**
     * Rotates a refresh token (invalidates old one and creates new).
     *
     * @param oldRefreshToken the old refresh token
     * @param user the user
     * @param deviceInfo device information
     * @param ipAddress client IP address
     * @param userAgent user agent string
     * @return the new refresh token
     */
    @Transactional
    public String rotateRefreshToken(String oldRefreshToken, User user,
            String deviceInfo, String ipAddress, String userAgent) {
        // Invalidate old token
        String oldTokenHash = hashToken(oldRefreshToken);
        sessionRepository.findByRefreshTokenHashAndValidTrue(oldTokenHash)
                .ifPresent(session -> session.revoke("Token rotated"));

        // Generate new token
        return generateRefreshToken(user, deviceInfo, ipAddress, userAgent);
    }

    /**
     * Invalidates a specific refresh token (logout).
     *
     * @param refreshToken the refresh token to invalidate
     */
    @Transactional
    public void invalidateRefreshToken(String refreshToken) {
        sessionRepository.invalidateByRefreshToken(
                refreshToken,
                "User logout",
                Instant.now()
        );
        log.debug("Invalidated refresh token");
    }

    /**
     * Invalidates all sessions for a user.
     *
     * @param userId the user ID
     */
    @Transactional
    public void invalidateAllUserSessions(UUID userId) {
        sessionRepository.invalidateAllUserSessions(
                userId,
                "User requested logout from all devices",
                Instant.now()
        );
        log.debug("Invalidated all sessions for user: {}", userId);
    }

    /**
     * Extracts the user ID from a token.
     *
     * @param token the JWT token
     * @return the user ID
     */
    public UUID extractUserId(String token) {
        Claims claims = validateAccessToken(token);
        return UUID.fromString(claims.getSubject());
    }

    /**
     * Extracts the email from a token.
     *
     * @param token the JWT token
     * @return the email
     */
    public String extractEmail(String token) {
        Claims claims = validateAccessToken(token);
        return claims.get("email", String.class);
    }

    /**
     * Extracts the role from a token.
     *
     * @param token the JWT token
     * @return the role
     */
    public String extractRole(String token) {
        Claims claims = validateAccessToken(token);
        return claims.get("role", String.class);
    }

    /**
     * Checks if a token is expired.
     *
     * @param token the JWT token
     * @return true if expired
     */
    public boolean isTokenExpired(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return claims.getExpiration().before(new Date());
        } catch (ExpiredJwtException e) {
            return true;
        } catch (Exception e) {
            return true;
        }
    }

    /**
     * Validates token and checks if it belongs to the user.
     *
     * @param token the JWT token
     * @param userDetails the user details
     * @return true if valid and belongs to user
     */
    public boolean isTokenValid(String token, UserDetails userDetails) {
        try {
            final String username = extractEmail(token);
            return username.equals(userDetails.getUsername()) && !isTokenExpired(token);
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Gets access token expiry in seconds.
     *
     * @return expiry in seconds
     */
    public long getAccessTokenExpirySeconds() {
        return accessTokenExpiry / 1000;
    }

    /**
     * Gets refresh token expiry in seconds.
     *
     * @return expiry in seconds
     */
    public long getRefreshTokenExpirySeconds() {
        return refreshTokenExpiry / 1000;
    }

    /**
     * Generates a secure random token.
     *
     * @return secure token string
     */
    public String generateSecureToken() {
        byte[] tokenBytes = new byte[32];
        secureRandom.nextBytes(tokenBytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
    }

    /**
     * Hashes a token using SHA-256.
     *
     * @param token the token to hash
     * @return the hashed token
     */
    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(token.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }

    /**
     * Scheduled task to clean up expired sessions.
     * Runs daily at midnight.
     */
    @Scheduled(cron = "0 0 0 * * *")
    @Transactional
    public void cleanupExpiredSessions() {
        Instant now = Instant.now();
        int deleted = sessionRepository.deleteExpiredSessions(now);
        log.info("Cleaned up {} expired sessions", deleted);

        // Also clean up old invalid sessions (older than 7 days)
        Instant threshold = now.minusSeconds(7 * 24 * 60 * 60);
        int deletedInvalid = sessionRepository.deleteOldInvalidSessions(threshold);
        log.info("Cleaned up {} old invalid sessions", deletedInvalid);
    }
}
