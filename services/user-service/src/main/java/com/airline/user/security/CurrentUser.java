package com.airline.user.security;

import org.springframework.security.core.annotation.AuthenticationPrincipal;

import java.lang.annotation.*;

/**
 * Custom annotation to inject the current authenticated user.
 * Can be used on controller method parameters.
 *
 * Example usage:
 * <pre>
 * {@code
 * @GetMapping("/profile")
 * public UserDto getProfile(@CurrentUser UserDetails userDetails) {
 *     // ...
 * }
 * }
 * </pre>
 */
@Target({ElementType.PARAMETER, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@AuthenticationPrincipal
public @interface CurrentUser {
}
