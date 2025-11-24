package com.airline.security;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Custom UserDetails implementation representing the authenticated user.
 * <p>
 * Contains user information extracted from JWT tokens and used throughout
 * the application for authorization decisions.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserPrincipal implements UserDetails {

    private static final long serialVersionUID = 1L;

    /**
     * Unique user identifier.
     */
    private UUID id;

    /**
     * User's email address (used as username).
     */
    private String email;

    /**
     * User's password (hashed, may be null for JWT-based auth).
     */
    private String password;

    /**
     * User's full name.
     */
    private String fullName;

    /**
     * User's first name.
     */
    private String firstName;

    /**
     * User's last name.
     */
    private String lastName;

    /**
     * User's roles.
     */
    private Set<String> roles;

    /**
     * Session ID for the current authentication session.
     */
    private String sessionId;

    /**
     * Indicates if the user's account is enabled.
     */
    @Builder.Default
    private boolean enabled = true;

    /**
     * Indicates if the user's account is not expired.
     */
    @Builder.Default
    private boolean accountNonExpired = true;

    /**
     * Indicates if the user's account is not locked.
     */
    @Builder.Default
    private boolean accountNonLocked = true;

    /**
     * Indicates if the user's credentials are not expired.
     */
    @Builder.Default
    private boolean credentialsNonExpired = true;

    /**
     * Indicates if email is verified.
     */
    @Builder.Default
    private boolean emailVerified = false;

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        if (roles == null || roles.isEmpty()) {
            return List.of();
        }
        return roles.stream()
                .map(role -> new SimpleGrantedAuthority(
                        role.startsWith(SecurityConstants.ROLE_PREFIX)
                                ? role
                                : SecurityConstants.ROLE_PREFIX + role))
                .collect(Collectors.toList());
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return accountNonExpired;
    }

    @Override
    public boolean isAccountNonLocked() {
        return accountNonLocked;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return credentialsNonExpired;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Checks if the user has a specific role.
     *
     * @param role the role to check
     * @return true if the user has the role
     */
    public boolean hasRole(String role) {
        if (roles == null) {
            return false;
        }
        String normalizedRole = role.startsWith(SecurityConstants.ROLE_PREFIX)
                ? role.substring(SecurityConstants.ROLE_PREFIX.length())
                : role;
        return roles.contains(normalizedRole);
    }

    /**
     * Checks if the user has any of the specified roles.
     *
     * @param checkRoles the roles to check
     * @return true if the user has any of the roles
     */
    public boolean hasAnyRole(String... checkRoles) {
        if (roles == null) {
            return false;
        }
        for (String role : checkRoles) {
            if (hasRole(role)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Checks if the user is an administrator.
     *
     * @return true if the user has admin role
     */
    public boolean isAdmin() {
        return hasRole(SecurityConstants.ROLE_ADMIN);
    }

    /**
     * Checks if the user is a travel agent.
     *
     * @return true if the user has agent role
     */
    public boolean isAgent() {
        return hasRole(SecurityConstants.ROLE_AGENT);
    }

    /**
     * Checks if the user is a customer.
     *
     * @return true if the user has customer role
     */
    public boolean isCustomer() {
        return hasRole(SecurityConstants.ROLE_CUSTOMER);
    }

    /**
     * Creates a UserPrincipal from JWT claims.
     *
     * @param userId    the user ID
     * @param email     the user email
     * @param fullName  the user's full name
     * @param roles     the user's roles
     * @param sessionId the session ID
     * @return a UserPrincipal instance
     */
    public static UserPrincipal fromJwtClaims(UUID userId, String email, String fullName,
                                               Set<String> roles, String sessionId) {
        return UserPrincipal.builder()
                .id(userId)
                .email(email)
                .fullName(fullName)
                .roles(roles)
                .sessionId(sessionId)
                .build();
    }
}
