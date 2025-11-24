package com.airline.user.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

/**
 * Entity representing an active user session with refresh token storage.
 * Used for managing JWT refresh tokens and tracking active sessions.
 */
@Entity
@Table(name = "user_sessions", schema = "users", indexes = {
    @Index(name = "idx_user_sessions_refresh_token", columnList = "refresh_token"),
    @Index(name = "idx_user_sessions_user_id", columnList = "user_id"),
    @Index(name = "idx_user_sessions_expires_at", columnList = "expires_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserSession {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "refresh_token", nullable = false, unique = true, length = 500)
    private String refreshToken;

    @Column(name = "refresh_token_hash", nullable = false, length = 255)
    private String refreshTokenHash;

    @Column(name = "device_info", length = 500)
    private String deviceInfo;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "user_agent", length = 500)
    private String userAgent;

    @Column(name = "is_valid", nullable = false)
    @Builder.Default
    private boolean valid = true;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "revocation_reason", length = 255)
    private String revocationReason;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "last_used_at")
    private Instant lastUsedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    /**
     * Checks if the session is currently valid and not expired.
     *
     * @return true if the session is valid and not expired
     */
    public boolean isValidAndNotExpired() {
        return valid && Instant.now().isBefore(expiresAt);
    }

    /**
     * Revokes the session with the specified reason.
     *
     * @param reason the reason for revocation
     */
    public void revoke(String reason) {
        this.valid = false;
        this.revokedAt = Instant.now();
        this.revocationReason = reason;
    }

    /**
     * Updates the last used timestamp to current time.
     */
    public void recordUsage() {
        this.lastUsedAt = Instant.now();
    }
}
