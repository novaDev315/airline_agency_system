package com.airline.user.repository;

import com.airline.user.entity.Role;
import com.airline.user.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for User entity operations.
 */
@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    /**
     * Finds a user by email address (case-insensitive).
     *
     * @param email the email address
     * @return Optional containing the user if found
     */
    Optional<User> findByEmailIgnoreCase(String email);

    /**
     * Checks if a user exists with the given email (case-insensitive).
     *
     * @param email the email address
     * @return true if a user exists with the email
     */
    boolean existsByEmailIgnoreCase(String email);

    /**
     * Finds a user by email verification token.
     *
     * @param token the verification token
     * @return Optional containing the user if found
     */
    Optional<User> findByEmailVerificationToken(String token);

    /**
     * Finds a user by password reset token.
     *
     * @param token the password reset token
     * @return Optional containing the user if found
     */
    Optional<User> findByPasswordResetToken(String token);

    /**
     * Finds all users by role with pagination.
     *
     * @param role the user role
     * @param pageable pagination information
     * @return Page of users with the specified role
     */
    Page<User> findByRole(Role role, Pageable pageable);

    /**
     * Finds all users with email verified status.
     *
     * @param emailVerified the verification status
     * @param pageable pagination information
     * @return Page of users with the specified verification status
     */
    Page<User> findByEmailVerified(boolean emailVerified, Pageable pageable);

    /**
     * Searches users by email or name (case-insensitive).
     *
     * @param searchTerm the search term
     * @param pageable pagination information
     * @return Page of matching users
     */
    @Query("SELECT u FROM User u WHERE " +
           "LOWER(u.email) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(u.firstName) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(u.lastName) LIKE LOWER(CONCAT('%', :searchTerm, '%'))")
    Page<User> searchUsers(@Param("searchTerm") String searchTerm, Pageable pageable);

    /**
     * Counts users by role.
     *
     * @param role the user role
     * @return count of users with the role
     */
    long countByRole(Role role);

    /**
     * Counts users created after a specific date.
     *
     * @param since the date to count from
     * @return count of users created after the date
     */
    long countByCreatedAtAfter(Instant since);

    /**
     * Updates the last login timestamp for a user.
     *
     * @param userId the user ID
     * @param lastLoginAt the login timestamp
     */
    @Modifying
    @Query("UPDATE User u SET u.lastLoginAt = :lastLoginAt WHERE u.id = :userId")
    void updateLastLoginAt(@Param("userId") UUID userId, @Param("lastLoginAt") Instant lastLoginAt);

    /**
     * Increments failed login attempts for a user.
     *
     * @param userId the user ID
     */
    @Modifying
    @Query("UPDATE User u SET u.failedLoginAttempts = u.failedLoginAttempts + 1 WHERE u.id = :userId")
    void incrementFailedLoginAttempts(@Param("userId") UUID userId);

    /**
     * Resets failed login attempts for a user.
     *
     * @param userId the user ID
     */
    @Modifying
    @Query("UPDATE User u SET u.failedLoginAttempts = 0 WHERE u.id = :userId")
    void resetFailedLoginAttempts(@Param("userId") UUID userId);

    /**
     * Locks a user account.
     *
     * @param userId the user ID
     */
    @Modifying
    @Query("UPDATE User u SET u.accountLocked = true WHERE u.id = :userId")
    void lockAccount(@Param("userId") UUID userId);

    /**
     * Unlocks a user account.
     *
     * @param userId the user ID
     */
    @Modifying
    @Query("UPDATE User u SET u.accountLocked = false, u.failedLoginAttempts = 0 WHERE u.id = :userId")
    void unlockAccount(@Param("userId") UUID userId);

    /**
     * Clears expired password reset tokens.
     *
     * @param now current timestamp
     * @return number of tokens cleared
     */
    @Modifying
    @Query("UPDATE User u SET u.passwordResetToken = null, u.passwordResetTokenExpiry = null " +
           "WHERE u.passwordResetTokenExpiry < :now")
    int clearExpiredPasswordResetTokens(@Param("now") Instant now);

    /**
     * Clears expired email verification tokens.
     *
     * @param now current timestamp
     * @return number of tokens cleared
     */
    @Modifying
    @Query("UPDATE User u SET u.emailVerificationToken = null, u.emailVerificationTokenExpiry = null " +
           "WHERE u.emailVerificationTokenExpiry < :now")
    int clearExpiredEmailVerificationTokens(@Param("now") Instant now);
}
