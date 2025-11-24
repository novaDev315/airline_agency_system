package com.airline.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Utility class for security-related operations.
 * <p>
 * Provides helper methods to access the current authenticated user
 * and perform security checks.
 */
@Component
public class SecurityUtils {

    /**
     * Gets the current authenticated user principal.
     *
     * @return an Optional containing the UserPrincipal if authenticated
     */
    public Optional<UserPrincipal> getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            return Optional.empty();
        }

        Object principal = authentication.getPrincipal();

        if (principal instanceof UserPrincipal userPrincipal) {
            return Optional.of(userPrincipal);
        }

        return Optional.empty();
    }

    /**
     * Gets the current authenticated user's ID.
     *
     * @return an Optional containing the user ID if authenticated
     */
    public Optional<UUID> getCurrentUserId() {
        return getCurrentUser().map(UserPrincipal::getId);
    }

    /**
     * Gets the current authenticated user's email.
     *
     * @return an Optional containing the user email if authenticated
     */
    public Optional<String> getCurrentUserEmail() {
        return getCurrentUser().map(UserPrincipal::getEmail);
    }

    /**
     * Gets the current authenticated user's roles.
     *
     * @return the set of roles or an empty set if not authenticated
     */
    public Set<String> getCurrentUserRoles() {
        return getCurrentUser()
                .map(UserPrincipal::getRoles)
                .orElse(Set.of());
    }

    /**
     * Gets the current authenticated user's session ID.
     *
     * @return an Optional containing the session ID if authenticated
     */
    public Optional<String> getCurrentSessionId() {
        return getCurrentUser().map(UserPrincipal::getSessionId);
    }

    /**
     * Checks if there is a currently authenticated user.
     *
     * @return true if a user is authenticated
     */
    public boolean isAuthenticated() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null &&
                authentication.isAuthenticated() &&
                authentication.getPrincipal() instanceof UserPrincipal;
    }

    /**
     * Checks if the current user has a specific role.
     *
     * @param role the role to check
     * @return true if the current user has the role
     */
    public boolean hasRole(String role) {
        return getCurrentUser()
                .map(user -> user.hasRole(role))
                .orElse(false);
    }

    /**
     * Checks if the current user has any of the specified roles.
     *
     * @param roles the roles to check
     * @return true if the current user has any of the roles
     */
    public boolean hasAnyRole(String... roles) {
        return getCurrentUser()
                .map(user -> user.hasAnyRole(roles))
                .orElse(false);
    }

    /**
     * Checks if the current user has all of the specified roles.
     *
     * @param roles the roles to check
     * @return true if the current user has all of the roles
     */
    public boolean hasAllRoles(String... roles) {
        Optional<UserPrincipal> currentUser = getCurrentUser();
        if (currentUser.isEmpty()) {
            return false;
        }

        UserPrincipal user = currentUser.get();
        for (String role : roles) {
            if (!user.hasRole(role)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Checks if the current user is an administrator.
     *
     * @return true if the current user is an admin
     */
    public boolean isAdmin() {
        return hasRole(SecurityConstants.ROLE_ADMIN);
    }

    /**
     * Checks if the current user is a travel agent.
     *
     * @return true if the current user is an agent
     */
    public boolean isAgent() {
        return hasRole(SecurityConstants.ROLE_AGENT);
    }

    /**
     * Checks if the current user is a customer.
     *
     * @return true if the current user is a customer
     */
    public boolean isCustomer() {
        return hasRole(SecurityConstants.ROLE_CUSTOMER);
    }

    /**
     * Checks if the current user is the owner of a resource.
     *
     * @param resourceOwnerId the ID of the resource owner
     * @return true if the current user is the owner
     */
    public boolean isResourceOwner(UUID resourceOwnerId) {
        return getCurrentUserId()
                .map(userId -> userId.equals(resourceOwnerId))
                .orElse(false);
    }

    /**
     * Checks if the current user can access a resource.
     * A user can access a resource if they are the owner or an admin.
     *
     * @param resourceOwnerId the ID of the resource owner
     * @return true if the current user can access the resource
     */
    public boolean canAccessResource(UUID resourceOwnerId) {
        return isAdmin() || isResourceOwner(resourceOwnerId);
    }

    /**
     * Gets the current user or throws an exception.
     *
     * @return the current user principal
     * @throws IllegalStateException if no user is authenticated
     */
    public UserPrincipal requireCurrentUser() {
        return getCurrentUser()
                .orElseThrow(() -> new IllegalStateException("No authenticated user found"));
    }

    /**
     * Gets the current user ID or throws an exception.
     *
     * @return the current user ID
     * @throws IllegalStateException if no user is authenticated
     */
    public UUID requireCurrentUserId() {
        return getCurrentUserId()
                .orElseThrow(() -> new IllegalStateException("No authenticated user found"));
    }

    /**
     * Gets the authorities of the current user as a set of strings.
     *
     * @return the set of authority names
     */
    public Set<String> getAuthorities() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return Set.of();
        }

        Collection<? extends GrantedAuthority> authorities = authentication.getAuthorities();
        return authorities.stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
    }

    /**
     * Clears the security context.
     */
    public void clearContext() {
        SecurityContextHolder.clearContext();
    }

    /**
     * Gets the current Authentication object.
     *
     * @return an Optional containing the Authentication if present
     */
    public Optional<Authentication> getAuthentication() {
        return Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication());
    }
}
