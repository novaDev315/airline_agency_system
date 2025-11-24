package com.airline.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.*;

/**
 * JWT token provider for generating and validating JSON Web Tokens.
 * <p>
 * Handles token creation, validation, and claim extraction for both
 * access and refresh tokens.
 */
@Slf4j
@Component
public class JwtTokenProvider {

    private final SecretKey secretKey;
    private final long accessTokenExpirationMs;
    private final long refreshTokenExpirationMs;
    private final String issuer;

    public JwtTokenProvider(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.access-token-expiration:#{900000}}") long accessTokenExpirationMs,
            @Value("${jwt.refresh-token-expiration:#{604800000}}") long refreshTokenExpirationMs,
            @Value("${jwt.issuer:airline-booking-system}") String issuer) {

        byte[] keyBytes = Decoders.BASE64.decode(secret);
        this.secretKey = Keys.hmacShaKeyFor(keyBytes);
        this.accessTokenExpirationMs = accessTokenExpirationMs;
        this.refreshTokenExpirationMs = refreshTokenExpirationMs;
        this.issuer = issuer;
    }

    /**
     * Generates an access token for the given user principal.
     *
     * @param principal the user principal
     * @return the generated JWT access token
     */
    public String generateAccessToken(UserPrincipal principal) {
        return generateToken(principal, SecurityConstants.TOKEN_TYPE_ACCESS, accessTokenExpirationMs);
    }

    /**
     * Generates a refresh token for the given user principal.
     *
     * @param principal the user principal
     * @return the generated JWT refresh token
     */
    public String generateRefreshToken(UserPrincipal principal) {
        return generateToken(principal, SecurityConstants.TOKEN_TYPE_REFRESH, refreshTokenExpirationMs);
    }

    /**
     * Generates a token with custom expiration.
     *
     * @param principal    the user principal
     * @param tokenType    the token type (ACCESS or REFRESH)
     * @param expirationMs the expiration time in milliseconds
     * @return the generated JWT token
     */
    public String generateToken(UserPrincipal principal, String tokenType, long expirationMs) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expirationMs);

        String sessionId = principal.getSessionId() != null
                ? principal.getSessionId()
                : UUID.randomUUID().toString();

        return Jwts.builder()
                .subject(principal.getId().toString())
                .issuer(issuer)
                .issuedAt(now)
                .expiration(expiryDate)
                .id(UUID.randomUUID().toString())
                .claim(SecurityConstants.CLAIM_USER_ID, principal.getId().toString())
                .claim(SecurityConstants.CLAIM_EMAIL, principal.getEmail())
                .claim(SecurityConstants.CLAIM_FULL_NAME, principal.getFullName())
                .claim(SecurityConstants.CLAIM_ROLES, principal.getRoles())
                .claim(SecurityConstants.CLAIM_TOKEN_TYPE, tokenType)
                .claim(SecurityConstants.CLAIM_SESSION_ID, sessionId)
                .signWith(secretKey)
                .compact();
    }

    /**
     * Validates the given JWT token.
     *
     * @param token the JWT token to validate
     * @return true if the token is valid
     */
    public boolean validateToken(String token) {
        try {
            Jwts.parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(token);
            return true;
        } catch (SignatureException ex) {
            log.error("Invalid JWT signature: {}", ex.getMessage());
        } catch (MalformedJwtException ex) {
            log.error("Invalid JWT token: {}", ex.getMessage());
        } catch (ExpiredJwtException ex) {
            log.error("Expired JWT token: {}", ex.getMessage());
        } catch (UnsupportedJwtException ex) {
            log.error("Unsupported JWT token: {}", ex.getMessage());
        } catch (IllegalArgumentException ex) {
            log.error("JWT claims string is empty: {}", ex.getMessage());
        }
        return false;
    }

    /**
     * Validates that the token is an access token.
     *
     * @param token the JWT token
     * @return true if the token is a valid access token
     */
    public boolean validateAccessToken(String token) {
        if (!validateToken(token)) {
            return false;
        }
        String tokenType = getTokenType(token);
        return SecurityConstants.TOKEN_TYPE_ACCESS.equals(tokenType);
    }

    /**
     * Validates that the token is a refresh token.
     *
     * @param token the JWT token
     * @return true if the token is a valid refresh token
     */
    public boolean validateRefreshToken(String token) {
        if (!validateToken(token)) {
            return false;
        }
        String tokenType = getTokenType(token);
        return SecurityConstants.TOKEN_TYPE_REFRESH.equals(tokenType);
    }

    /**
     * Extracts the user ID from the JWT token.
     *
     * @param token the JWT token
     * @return the user ID
     */
    public UUID getUserId(String token) {
        Claims claims = getClaims(token);
        String userId = claims.get(SecurityConstants.CLAIM_USER_ID, String.class);
        return UUID.fromString(userId);
    }

    /**
     * Extracts the email from the JWT token.
     *
     * @param token the JWT token
     * @return the user email
     */
    public String getEmail(String token) {
        Claims claims = getClaims(token);
        return claims.get(SecurityConstants.CLAIM_EMAIL, String.class);
    }

    /**
     * Extracts the user's full name from the JWT token.
     *
     * @param token the JWT token
     * @return the user's full name
     */
    public String getFullName(String token) {
        Claims claims = getClaims(token);
        return claims.get(SecurityConstants.CLAIM_FULL_NAME, String.class);
    }

    /**
     * Extracts the roles from the JWT token.
     *
     * @param token the JWT token
     * @return the set of roles
     */
    @SuppressWarnings("unchecked")
    public Set<String> getRoles(String token) {
        Claims claims = getClaims(token);
        List<String> rolesList = claims.get(SecurityConstants.CLAIM_ROLES, List.class);
        return rolesList != null ? new HashSet<>(rolesList) : Set.of();
    }

    /**
     * Extracts the token type from the JWT token.
     *
     * @param token the JWT token
     * @return the token type (ACCESS or REFRESH)
     */
    public String getTokenType(String token) {
        Claims claims = getClaims(token);
        return claims.get(SecurityConstants.CLAIM_TOKEN_TYPE, String.class);
    }

    /**
     * Extracts the session ID from the JWT token.
     *
     * @param token the JWT token
     * @return the session ID
     */
    public String getSessionId(String token) {
        Claims claims = getClaims(token);
        return claims.get(SecurityConstants.CLAIM_SESSION_ID, String.class);
    }

    /**
     * Extracts the expiration date from the JWT token.
     *
     * @param token the JWT token
     * @return the expiration date
     */
    public Date getExpiration(String token) {
        Claims claims = getClaims(token);
        return claims.getExpiration();
    }

    /**
     * Checks if the token is expired.
     *
     * @param token the JWT token
     * @return true if the token is expired
     */
    public boolean isTokenExpired(String token) {
        try {
            Date expiration = getExpiration(token);
            return expiration.before(new Date());
        } catch (Exception e) {
            return true;
        }
    }

    /**
     * Extracts a UserPrincipal from the JWT token.
     *
     * @param token the JWT token
     * @return the user principal
     */
    public UserPrincipal getUserPrincipal(String token) {
        Claims claims = getClaims(token);

        return UserPrincipal.builder()
                .id(UUID.fromString(claims.get(SecurityConstants.CLAIM_USER_ID, String.class)))
                .email(claims.get(SecurityConstants.CLAIM_EMAIL, String.class))
                .fullName(claims.get(SecurityConstants.CLAIM_FULL_NAME, String.class))
                .roles(getRoles(token))
                .sessionId(claims.get(SecurityConstants.CLAIM_SESSION_ID, String.class))
                .build();
    }

    /**
     * Gets the time remaining until token expiration in milliseconds.
     *
     * @param token the JWT token
     * @return the remaining time in milliseconds
     */
    public long getRemainingTime(String token) {
        Date expiration = getExpiration(token);
        return expiration.getTime() - System.currentTimeMillis();
    }

    /**
     * Extracts all claims from the JWT token.
     *
     * @param token the JWT token
     * @return the claims
     */
    private Claims getClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
