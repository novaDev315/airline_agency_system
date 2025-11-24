package com.airline.user.repository;

import com.airline.user.entity.UserProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for UserProfile entity operations.
 */
@Repository
public interface UserProfileRepository extends JpaRepository<UserProfile, UUID> {

    /**
     * Finds a profile by user ID.
     *
     * @param userId the user ID
     * @return Optional containing the profile if found
     */
    Optional<UserProfile> findByUserId(UUID userId);

    /**
     * Checks if a profile exists for a user.
     *
     * @param userId the user ID
     * @return true if a profile exists
     */
    boolean existsByUserId(UUID userId);
}
