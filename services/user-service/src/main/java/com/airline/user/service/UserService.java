package com.airline.user.service;

import com.airline.user.dto.PagedResponse;
import com.airline.user.dto.UpdateProfileRequest;
import com.airline.user.dto.UserDto;
import com.airline.user.entity.Role;
import com.airline.user.entity.User;
import com.airline.user.entity.UserProfile;
import com.airline.user.exception.UserNotFoundException;
import com.airline.user.mapper.UserMapper;
import com.airline.user.repository.UserProfileRepository;
import com.airline.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Service for user management operations.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final UserMapper userMapper;

    /**
     * Gets a user by ID.
     *
     * @param userId the user ID
     * @return the user DTO
     * @throws UserNotFoundException if user not found
     */
    @Transactional(readOnly = true)
    public UserDto getUserById(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        return userMapper.toDto(user);
    }

    /**
     * Gets a user by email.
     *
     * @param email the email
     * @return the user DTO
     * @throws UserNotFoundException if user not found
     */
    @Transactional(readOnly = true)
    public UserDto getUserByEmail(String email) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UserNotFoundException("email", email));
        return userMapper.toDto(user);
    }

    /**
     * Gets the current user profile.
     *
     * @param userId the user ID
     * @return the user DTO with full profile
     */
    @Transactional(readOnly = true)
    public UserDto getCurrentUserProfile(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));

        // Eagerly load profile if exists
        if (user.getProfile() != null) {
            user.getProfile().getId(); // Force initialization
        }

        return userMapper.toDto(user);
    }

    /**
     * Updates the current user profile.
     *
     * @param userId the user ID
     * @param request the update request
     * @return the updated user DTO
     */
    @Transactional
    public UserDto updateCurrentUserProfile(UUID userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));

        // Update user fields
        userMapper.updateUserFromRequest(request, user);

        // Update or create profile
        UserProfile profile = user.getProfile();
        if (profile == null) {
            profile = UserProfile.builder()
                    .user(user)
                    .build();
            user.setProfile(profile);
        }
        userMapper.updateProfileFromRequest(request, profile);

        User savedUser = userRepository.save(user);
        log.info("Updated profile for user: {}", savedUser.getEmail());

        return userMapper.toDto(savedUser);
    }

    /**
     * Gets all users with pagination (admin only).
     *
     * @param pageable pagination information
     * @return paged response of users
     */
    @Transactional(readOnly = true)
    public PagedResponse<UserDto> getAllUsers(Pageable pageable) {
        Page<User> userPage = userRepository.findAll(pageable);
        Page<UserDto> dtoPage = userPage.map(userMapper::toBasicDto);
        return PagedResponse.from(dtoPage);
    }

    /**
     * Gets users by role with pagination (admin only).
     *
     * @param role the role to filter by
     * @param pageable pagination information
     * @return paged response of users
     */
    @Transactional(readOnly = true)
    public PagedResponse<UserDto> getUsersByRole(Role role, Pageable pageable) {
        Page<User> userPage = userRepository.findByRole(role, pageable);
        Page<UserDto> dtoPage = userPage.map(userMapper::toBasicDto);
        return PagedResponse.from(dtoPage);
    }

    /**
     * Searches users by email or name (admin only).
     *
     * @param searchTerm the search term
     * @param pageable pagination information
     * @return paged response of users
     */
    @Transactional(readOnly = true)
    public PagedResponse<UserDto> searchUsers(String searchTerm, Pageable pageable) {
        Page<User> userPage = userRepository.searchUsers(searchTerm, pageable);
        Page<UserDto> dtoPage = userPage.map(userMapper::toBasicDto);
        return PagedResponse.from(dtoPage);
    }

    /**
     * Locks a user account (admin only).
     *
     * @param userId the user ID to lock
     */
    @Transactional
    public void lockUserAccount(UUID userId) {
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(userId);
        }
        userRepository.lockAccount(userId);
        log.info("Locked account for user: {}", userId);
    }

    /**
     * Unlocks a user account (admin only).
     *
     * @param userId the user ID to unlock
     */
    @Transactional
    public void unlockUserAccount(UUID userId) {
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(userId);
        }
        userRepository.unlockAccount(userId);
        log.info("Unlocked account for user: {}", userId);
    }

    /**
     * Updates user role (admin only).
     *
     * @param userId the user ID
     * @param role the new role
     * @return the updated user DTO
     */
    @Transactional
    public UserDto updateUserRole(UUID userId, Role role) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));

        user.setRole(role);
        User savedUser = userRepository.save(user);
        log.info("Updated role to {} for user: {}", role, savedUser.getEmail());

        return userMapper.toBasicDto(savedUser);
    }

    /**
     * Deletes a user account (admin only).
     *
     * @param userId the user ID to delete
     */
    @Transactional
    public void deleteUser(UUID userId) {
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(userId);
        }
        userRepository.deleteById(userId);
        log.info("Deleted user: {}", userId);
    }

    /**
     * Gets user statistics.
     *
     * @return user statistics map
     */
    @Transactional(readOnly = true)
    public java.util.Map<String, Long> getUserStatistics() {
        return java.util.Map.of(
                "totalUsers", userRepository.count(),
                "customers", userRepository.countByRole(Role.CUSTOMER),
                "agents", userRepository.countByRole(Role.AGENT),
                "admins", userRepository.countByRole(Role.ADMIN)
        );
    }
}
