package com.airline.user.repository;

import com.airline.user.entity.UserSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for UserSession entity operations.
 */
@Repository
public interface UserSessionRepository extends JpaRepository<UserSession, UUID> {

    /**
     * Finds a session by refresh token.
     *
     * @param refreshToken the refresh token
     * @return Optional containing the session if found
     */
    Optional<UserSession> findByRefreshToken(String refreshToken);

    /**
     * Finds a valid session by refresh token hash.
     *
     * @param refreshTokenHash the hashed refresh token
     * @return Optional containing the session if found
     */
    Optional<UserSession> findByRefreshTokenHashAndValidTrue(String refreshTokenHash);

    /**
     * Finds all valid sessions for a user.
     *
     * @param userId the user ID
     * @return list of valid sessions
     */
    List<UserSession> findByUserIdAndValidTrue(UUID userId);

    /**
     * Finds all sessions for a user.
     *
     * @param userId the user ID
     * @return list of all sessions
     */
    List<UserSession> findByUserId(UUID userId);

    /**
     * Counts valid sessions for a user.
     *
     * @param userId the user ID
     * @return count of valid sessions
     */
    long countByUserIdAndValidTrue(UUID userId);

    /**
     * Invalidates a session by refresh token.
     *
     * @param refreshToken the refresh token
     * @param reason the revocation reason
     * @param revokedAt the revocation timestamp
     */
    @Modifying
    @Query("UPDATE UserSession s SET s.valid = false, s.revokedAt = :revokedAt, s.revocationReason = :reason " +
           "WHERE s.refreshToken = :refreshToken")
    void invalidateByRefreshToken(
            @Param("refreshToken") String refreshToken,
            @Param("reason") String reason,
            @Param("revokedAt") Instant revokedAt
    );

    /**
     * Invalidates all sessions for a user.
     *
     * @param userId the user ID
     * @param reason the revocation reason
     * @param revokedAt the revocation timestamp
     */
    @Modifying
    @Query("UPDATE UserSession s SET s.valid = false, s.revokedAt = :revokedAt, s.revocationReason = :reason " +
           "WHERE s.user.id = :userId AND s.valid = true")
    void invalidateAllUserSessions(
            @Param("userId") UUID userId,
            @Param("reason") String reason,
            @Param("revokedAt") Instant revokedAt
    );

    /**
     * Invalidates all sessions for a user except the current one.
     *
     * @param userId the user ID
     * @param currentSessionId the session to keep valid
     * @param reason the revocation reason
     * @param revokedAt the revocation timestamp
     */
    @Modifying
    @Query("UPDATE UserSession s SET s.valid = false, s.revokedAt = :revokedAt, s.revocationReason = :reason " +
           "WHERE s.user.id = :userId AND s.id != :currentSessionId AND s.valid = true")
    void invalidateOtherSessions(
            @Param("userId") UUID userId,
            @Param("currentSessionId") UUID currentSessionId,
            @Param("reason") String reason,
            @Param("revokedAt") Instant revokedAt
    );

    /**
     * Deletes expired sessions.
     *
     * @param expiryThreshold sessions expired before this time will be deleted
     * @return number of sessions deleted
     */
    @Modifying
    @Query("DELETE FROM UserSession s WHERE s.expiresAt < :expiryThreshold")
    int deleteExpiredSessions(@Param("expiryThreshold") Instant expiryThreshold);

    /**
     * Deletes invalid sessions older than threshold.
     *
     * @param threshold sessions revoked before this time will be deleted
     * @return number of sessions deleted
     */
    @Modifying
    @Query("DELETE FROM UserSession s WHERE s.valid = false AND s.revokedAt < :threshold")
    int deleteOldInvalidSessions(@Param("threshold") Instant threshold);

    /**
     * Updates the last used timestamp for a session.
     *
     * @param sessionId the session ID
     * @param lastUsedAt the timestamp
     */
    @Modifying
    @Query("UPDATE UserSession s SET s.lastUsedAt = :lastUsedAt WHERE s.id = :sessionId")
    void updateLastUsedAt(@Param("sessionId") UUID sessionId, @Param("lastUsedAt") Instant lastUsedAt);

    /**
     * Checks if a refresh token exists and is valid.
     *
     * @param refreshTokenHash the hashed refresh token
     * @return true if the token exists and is valid
     */
    boolean existsByRefreshTokenHashAndValidTrue(String refreshTokenHash);
}
