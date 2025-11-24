package com.airline.user.controller;

import com.airline.user.dto.*;
import com.airline.user.entity.Role;
import com.airline.user.security.CurrentUser;
import com.airline.user.service.AuthService;
import com.airline.user.service.TokenService;
import com.airline.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

/**
 * REST controller for user management operations.
 * Handles user profile management and admin operations.
 */
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Users", description = "User management endpoints")
@SecurityRequirement(name = "bearerAuth")
public class UserController {

    private final UserService userService;
    private final AuthService authService;
    private final TokenService tokenService;

    /**
     * Gets the current authenticated user's profile.
     *
     * @param userDetails the current user
     * @return the user profile
     */
    @GetMapping("/me")
    @Operation(summary = "Get current user profile", description = "Returns the profile of the authenticated user")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Profile retrieved successfully",
                    content = @Content(schema = @Schema(implementation = ApiResponse.class))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "401",
                    description = "Not authenticated"
            )
    })
    public ResponseEntity<ApiResponse<UserDto>> getCurrentUser(
            @CurrentUser UserDetails userDetails) {
        log.debug("Getting profile for user: {}", userDetails.getUsername());
        UserDto user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(user));
    }

    /**
     * Updates the current authenticated user's profile.
     *
     * @param userDetails the current user
     * @param request the update request
     * @return the updated profile
     */
    @PutMapping("/me")
    @Operation(summary = "Update current user profile", description = "Updates the profile of the authenticated user")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Profile updated successfully"
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Invalid request data"
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "401",
                    description = "Not authenticated"
            )
    })
    public ResponseEntity<ApiResponse<UserDto>> updateCurrentUser(
            @CurrentUser UserDetails userDetails,
            @Valid @RequestBody UpdateProfileRequest request) {
        log.info("Updating profile for user: {}", userDetails.getUsername());
        UserDto existingUser = userService.getUserByEmail(userDetails.getUsername());
        UserDto updatedUser = userService.updateCurrentUserProfile(existingUser.getId(), request);
        return ResponseEntity.ok(ApiResponse.success(updatedUser, "Profile updated successfully"));
    }

    /**
     * Changes the current user's password.
     *
     * @param userDetails the current user
     * @param request the password change request
     * @return success message
     */
    @PostMapping("/me/change-password")
    @Operation(summary = "Change password", description = "Changes the password for the authenticated user")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Password changed successfully"
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Invalid current password"
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "401",
                    description = "Not authenticated"
            )
    })
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @CurrentUser UserDetails userDetails,
            @Valid @RequestBody ChangePasswordRequest request) {
        log.info("Password change request for user: {}", userDetails.getUsername());
        UserDto user = userService.getUserByEmail(userDetails.getUsername());
        authService.changePassword(user.getId(), request.getCurrentPassword(), request.getNewPassword());
        return ResponseEntity.ok(ApiResponse.success("Password changed successfully"));
    }

    /**
     * Logs out from all devices.
     *
     * @param userDetails the current user
     * @return success message
     */
    @PostMapping("/me/logout-all")
    @Operation(summary = "Logout from all devices", description = "Invalidates all sessions for the user")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Logged out from all devices"
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "401",
                    description = "Not authenticated"
            )
    })
    public ResponseEntity<ApiResponse<Void>> logoutAllDevices(
            @CurrentUser UserDetails userDetails) {
        log.info("Logout all devices for user: {}", userDetails.getUsername());
        UserDto user = userService.getUserByEmail(userDetails.getUsername());
        authService.logoutAllDevices(user.getId());
        return ResponseEntity.ok(ApiResponse.success("Logged out from all devices"));
    }

    // ==================== Admin Endpoints ====================

    /**
     * Gets a user by ID (admin only).
     *
     * @param id the user ID
     * @return the user profile
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get user by ID (Admin)", description = "Returns user profile by ID - Admin only")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "User found"
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "403",
                    description = "Access denied"
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "User not found"
            )
    })
    public ResponseEntity<ApiResponse<UserDto>> getUserById(
            @PathVariable UUID id) {
        log.debug("Admin getting user: {}", id);
        UserDto user = userService.getUserById(id);
        return ResponseEntity.ok(ApiResponse.success(user));
    }

    /**
     * Gets all users with pagination (admin only).
     *
     * @param pageable pagination parameters
     * @return paged list of users
     */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List all users (Admin)", description = "Returns paginated list of users - Admin only")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Users retrieved"
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "403",
                    description = "Access denied"
            )
    })
    public ResponseEntity<ApiResponse<PagedResponse<UserDto>>> getAllUsers(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable,
            @Parameter(description = "Filter by role")
            @RequestParam(required = false) Role role,
            @Parameter(description = "Search by email or name")
            @RequestParam(required = false) String search) {
        log.debug("Admin listing users - page: {}, role: {}, search: {}",
                pageable.getPageNumber(), role, search);

        PagedResponse<UserDto> users;
        if (search != null && !search.isBlank()) {
            users = userService.searchUsers(search, pageable);
        } else if (role != null) {
            users = userService.getUsersByRole(role, pageable);
        } else {
            users = userService.getAllUsers(pageable);
        }

        return ResponseEntity.ok(ApiResponse.success(users));
    }

    /**
     * Locks a user account (admin only).
     *
     * @param id the user ID
     * @return success message
     */
    @PostMapping("/{id}/lock")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Lock user account (Admin)", description = "Locks a user account - Admin only")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Account locked"
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "403",
                    description = "Access denied"
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "User not found"
            )
    })
    public ResponseEntity<ApiResponse<Void>> lockUserAccount(
            @PathVariable UUID id) {
        log.info("Admin locking account: {}", id);
        userService.lockUserAccount(id);
        tokenService.invalidateAllUserSessions(id);
        return ResponseEntity.ok(ApiResponse.success("Account locked successfully"));
    }

    /**
     * Unlocks a user account (admin only).
     *
     * @param id the user ID
     * @return success message
     */
    @PostMapping("/{id}/unlock")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Unlock user account (Admin)", description = "Unlocks a user account - Admin only")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Account unlocked"
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "403",
                    description = "Access denied"
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "User not found"
            )
    })
    public ResponseEntity<ApiResponse<Void>> unlockUserAccount(
            @PathVariable UUID id) {
        log.info("Admin unlocking account: {}", id);
        userService.unlockUserAccount(id);
        return ResponseEntity.ok(ApiResponse.success("Account unlocked successfully"));
    }

    /**
     * Updates a user's role (admin only).
     *
     * @param id the user ID
     * @param role the new role
     * @return the updated user
     */
    @PutMapping("/{id}/role")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update user role (Admin)", description = "Changes user role - Admin only")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Role updated"
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "403",
                    description = "Access denied"
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "User not found"
            )
    })
    public ResponseEntity<ApiResponse<UserDto>> updateUserRole(
            @PathVariable UUID id,
            @RequestParam Role role) {
        log.info("Admin updating role for user {} to {}", id, role);
        UserDto user = userService.updateUserRole(id, role);
        return ResponseEntity.ok(ApiResponse.success(user, "Role updated successfully"));
    }

    /**
     * Deletes a user account (admin only).
     *
     * @param id the user ID
     * @return success message
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete user (Admin)", description = "Deletes a user account - Admin only")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "User deleted"
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "403",
                    description = "Access denied"
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "User not found"
            )
    })
    public ResponseEntity<ApiResponse<Void>> deleteUser(
            @PathVariable UUID id) {
        log.info("Admin deleting user: {}", id);
        tokenService.invalidateAllUserSessions(id);
        userService.deleteUser(id);
        return ResponseEntity.ok(ApiResponse.success("User deleted successfully"));
    }

    /**
     * Gets user statistics (admin only).
     *
     * @return statistics map
     */
    @GetMapping("/statistics")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get user statistics (Admin)", description = "Returns user count statistics - Admin only")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Statistics retrieved"
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "403",
                    description = "Access denied"
            )
    })
    public ResponseEntity<ApiResponse<Map<String, Long>>> getUserStatistics() {
        log.debug("Admin getting user statistics");
        Map<String, Long> stats = userService.getUserStatistics();
        return ResponseEntity.ok(ApiResponse.success(stats));
    }
}

/**
 * Request DTO for changing password.
 */
record ChangePasswordRequest(
        @NotBlank(message = "Current password is required")
        String currentPassword,

        @NotBlank(message = "New password is required")
        @Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
        String newPassword
) {}
