package com.airline.user.service;

import com.airline.user.dto.*;
import com.airline.user.entity.Role;
import com.airline.user.entity.User;
import com.airline.user.entity.UserProfile;
import com.airline.user.entity.UserSession;
import com.airline.user.exception.*;
import com.airline.user.mapper.UserMapper;
import com.airline.user.repository.UserRepository;
import com.airline.user.repository.UserSessionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Service for authentication operations including registration,
 * login, token management, and password reset.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final UserSessionRepository sessionRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final UserMapper userMapper;

    @Value("${app.security.max-failed-attempts:5}")
    private int maxFailedAttempts;

    @Value("${app.security.verification-token-expiry-hours:24}")
    private int verificationTokenExpiryHours;

    @Value("${app.security.password-reset-token-expiry-hours:1}")
    private int passwordResetTokenExpiryHours;

    /**
     * Registers a new user.
     *
     * @param request the registration request
     * @return the created user DTO
     * @throws EmailAlreadyExistsException if email is already registered
     */
    @Transactional
    public UserDto register(RegisterRequest request) {
        // Check if email already exists
        if (userRepository.existsByEmailIgnoreCase(request.getEmail())) {
            throw new EmailAlreadyExistsException(request.getEmail());
        }

        // Create user entity
        User user = userMapper.toEntity(request);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRole(Role.CUSTOMER);
        user.setEmailVerified(false);

        // Generate email verification token
        String verificationToken = tokenService.generateSecureToken();
        user.setEmailVerificationToken(verificationToken);
        user.setEmailVerificationTokenExpiry(
                Instant.now().plus(verificationTokenExpiryHours, ChronoUnit.HOURS)
        );

        // Create empty profile
        UserProfile profile = UserProfile.builder()
                .user(user)
                .phoneNumber(request.getPhoneNumber())
                .build();
        user.setProfile(profile);

        User savedUser = userRepository.save(user);
        log.info("Registered new user: {}", savedUser.getEmail());

        // TODO: Send verification email asynchronously
        // emailService.sendVerificationEmail(savedUser, verificationToken);

        return userMapper.toBasicDto(savedUser);
    }

    /**
     * Authenticates a user and returns tokens.
     *
     * @param request the login request
     * @param deviceInfo device information
     * @param ipAddress client IP address
     * @param userAgent user agent string
     * @return login response with tokens
     * @throws InvalidCredentialsException if credentials are invalid
     * @throws AccountLockedException if account is locked
     */
    @Transactional
    public LoginResponse login(LoginRequest request, String deviceInfo,
            String ipAddress, String userAgent) {
        // Find user by email
        User user = userRepository.findByEmailIgnoreCase(request.getEmail())
                .orElseThrow(InvalidCredentialsException::new);

        // Check if account is locked
        if (user.isAccountLocked()) {
            throw new AccountLockedException();
        }

        // Verify password
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            handleFailedLogin(user);
            throw new InvalidCredentialsException();
        }

        // Check if email is verified (optional - can be enabled/disabled via config)
        // if (!user.isEmailVerified()) {
        //     throw new EmailNotVerifiedException();
        // }

        // Record successful login
        user.recordSuccessfulLogin();
        userRepository.save(user);

        // Generate tokens
        String accessToken = tokenService.generateAccessToken(user);
        String refreshToken = tokenService.generateRefreshToken(user, deviceInfo, ipAddress, userAgent);

        log.info("User logged in: {}", user.getEmail());

        return LoginResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(tokenService.getAccessTokenExpirySeconds())
                .refreshExpiresIn(tokenService.getRefreshTokenExpirySeconds())
                .user(userMapper.toBasicDto(user))
                .build();
    }

    /**
     * Refreshes an access token using a valid refresh token.
     *
     * @param request the refresh request
     * @param deviceInfo device information
     * @param ipAddress client IP address
     * @param userAgent user agent string
     * @return token refresh response
     * @throws InvalidTokenException if refresh token is invalid
     */
    @Transactional
    public TokenRefreshResponse refreshToken(TokenRefreshRequest request,
            String deviceInfo, String ipAddress, String userAgent) {
        // Validate refresh token
        UserSession session = tokenService.validateRefreshToken(request.getRefreshToken());
        User user = session.getUser();

        // Check if account is still valid
        if (user.isAccountLocked()) {
            tokenService.invalidateAllUserSessions(user.getId());
            throw new AccountLockedException();
        }

        // Generate new tokens (with rotation)
        String newAccessToken = tokenService.generateAccessToken(user);
        String newRefreshToken = tokenService.rotateRefreshToken(
                request.getRefreshToken(), user, deviceInfo, ipAddress, userAgent);

        log.debug("Refreshed tokens for user: {}", user.getEmail());

        return TokenRefreshResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(newRefreshToken)
                .tokenType("Bearer")
                .expiresIn(tokenService.getAccessTokenExpirySeconds())
                .refreshExpiresIn(tokenService.getRefreshTokenExpirySeconds())
                .build();
    }

    /**
     * Logs out a user by invalidating the refresh token.
     *
     * @param refreshToken the refresh token to invalidate
     */
    @Transactional
    public void logout(String refreshToken) {
        tokenService.invalidateRefreshToken(refreshToken);
        log.debug("User logged out");
    }

    /**
     * Logs out from all devices by invalidating all sessions.
     *
     * @param userId the user ID
     */
    @Transactional
    public void logoutAllDevices(UUID userId) {
        tokenService.invalidateAllUserSessions(userId);
        log.info("User logged out from all devices: {}", userId);
    }

    /**
     * Verifies a user's email using the verification token.
     *
     * @param token the verification token
     * @throws InvalidTokenException if token is invalid or expired
     */
    @Transactional
    public void verifyEmail(String token) {
        User user = userRepository.findByEmailVerificationToken(token)
                .orElseThrow(() -> new InvalidTokenException("Invalid verification token"));

        if (user.getEmailVerificationTokenExpiry() == null ||
                Instant.now().isAfter(user.getEmailVerificationTokenExpiry())) {
            throw new InvalidTokenException("Verification token has expired");
        }

        user.setEmailVerified(true);
        user.setEmailVerificationToken(null);
        user.setEmailVerificationTokenExpiry(null);
        userRepository.save(user);

        log.info("Email verified for user: {}", user.getEmail());
    }

    /**
     * Resends the email verification token.
     *
     * @param email the user's email
     */
    @Transactional
    public void resendVerificationEmail(String email) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UserNotFoundException("email", email));

        if (user.isEmailVerified()) {
            throw new IllegalArgumentException("Email is already verified");
        }

        // Generate new verification token
        String verificationToken = tokenService.generateSecureToken();
        user.setEmailVerificationToken(verificationToken);
        user.setEmailVerificationTokenExpiry(
                Instant.now().plus(verificationTokenExpiryHours, ChronoUnit.HOURS)
        );
        userRepository.save(user);

        log.info("Resent verification email to: {}", email);

        // TODO: Send verification email asynchronously
        // emailService.sendVerificationEmail(user, verificationToken);
    }

    /**
     * Initiates password reset by generating a reset token.
     *
     * @param request the forgot password request
     */
    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        // Find user but don't reveal if email exists
        userRepository.findByEmailIgnoreCase(request.getEmail())
                .ifPresent(user -> {
                    String resetToken = tokenService.generateSecureToken();
                    user.setPasswordResetToken(resetToken);
                    user.setPasswordResetTokenExpiry(
                            Instant.now().plus(passwordResetTokenExpiryHours, ChronoUnit.HOURS)
                    );
                    userRepository.save(user);

                    log.info("Password reset requested for: {}", user.getEmail());

                    // TODO: Send password reset email asynchronously
                    // emailService.sendPasswordResetEmail(user, resetToken);
                });

        // Always log the attempt (don't reveal whether user exists)
        log.debug("Password reset requested for email: {}", request.getEmail());
    }

    /**
     * Resets password using the reset token.
     *
     * @param request the reset password request
     * @throws InvalidTokenException if token is invalid or expired
     */
    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        User user = userRepository.findByPasswordResetToken(request.getToken())
                .orElseThrow(() -> new InvalidTokenException("Invalid password reset token"));

        if (user.getPasswordResetTokenExpiry() == null ||
                Instant.now().isAfter(user.getPasswordResetTokenExpiry())) {
            throw new InvalidTokenException("Password reset token has expired");
        }

        // Update password
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        user.setPasswordResetToken(null);
        user.setPasswordResetTokenExpiry(null);
        user.resetFailedLoginAttempts();
        user.setAccountLocked(false);
        userRepository.save(user);

        // Invalidate all existing sessions for security
        tokenService.invalidateAllUserSessions(user.getId());

        log.info("Password reset completed for: {}", user.getEmail());
    }

    /**
     * Changes the password for an authenticated user.
     *
     * @param userId the user ID
     * @param currentPassword the current password
     * @param newPassword the new password
     * @throws InvalidCredentialsException if current password is incorrect
     */
    @Transactional
    public void changePassword(UUID userId, String currentPassword, String newPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));

        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new InvalidCredentialsException("Current password is incorrect");
        }

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        // Invalidate all other sessions for security
        sessionRepository.invalidateAllUserSessions(userId, "Password changed", Instant.now());

        log.info("Password changed for user: {}", user.getEmail());
    }

    /**
     * Handles a failed login attempt.
     *
     * @param user the user
     */
    private void handleFailedLogin(User user) {
        user.incrementFailedLoginAttempts();

        if (user.getFailedLoginAttempts() >= maxFailedAttempts) {
            user.setAccountLocked(true);
            log.warn("Account locked due to {} failed login attempts: {}",
                    maxFailedAttempts, user.getEmail());
        }

        userRepository.save(user);
    }

    /**
     * Scheduled task to clean up expired tokens.
     * Runs every hour.
     */
    @Scheduled(fixedRate = 3600000) // Every hour
    @Transactional
    public void cleanupExpiredTokens() {
        Instant now = Instant.now();
        int passwordTokens = userRepository.clearExpiredPasswordResetTokens(now);
        int verificationTokens = userRepository.clearExpiredEmailVerificationTokens(now);

        if (passwordTokens > 0 || verificationTokens > 0) {
            log.info("Cleaned up {} expired password reset tokens and {} verification tokens",
                    passwordTokens, verificationTokens);
        }
    }
}
