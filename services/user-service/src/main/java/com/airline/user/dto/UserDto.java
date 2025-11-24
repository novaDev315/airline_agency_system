package com.airline.user.dto;

import com.airline.user.entity.Role;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Data Transfer Object for user information.
 * Used for API responses containing user details.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserDto {

    private UUID id;
    private String email;
    private String firstName;
    private String lastName;
    private String fullName;
    private Role role;
    private boolean emailVerified;
    private Instant lastLoginAt;
    private Instant createdAt;

    // Profile fields
    private String phoneNumber;
    private LocalDate dateOfBirth;
    private String gender;
    private String nationality;
    private String passportNumber;
    private LocalDate passportExpiry;
    private String passportCountry;
    private String addressLine1;
    private String addressLine2;
    private String city;
    private String state;
    private String postalCode;
    private String country;
    private String preferredLanguage;
    private String preferredCurrency;
    private boolean marketingOptIn;
    private boolean smsNotifications;
    private boolean emailNotifications;
    private String frequentFlyerNumber;
    private String frequentFlyerProgram;
    private String knownTravelerNumber;
    private String redressNumber;
}
