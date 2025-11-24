package com.airline.user.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Request DTO for updating user profile information.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateProfileRequest {

    @Size(min = 1, max = 100, message = "First name must be between 1 and 100 characters")
    private String firstName;

    @Size(min = 1, max = 100, message = "Last name must be between 1 and 100 characters")
    private String lastName;

    @Size(max = 20, message = "Phone number must not exceed 20 characters")
    @Pattern(regexp = "^\\+?[0-9\\-\\s]+$", message = "Invalid phone number format")
    private String phoneNumber;

    private LocalDate dateOfBirth;

    @Size(max = 20, message = "Gender must not exceed 20 characters")
    private String gender;

    @Size(max = 100, message = "Nationality must not exceed 100 characters")
    private String nationality;

    @Size(max = 50, message = "Passport number must not exceed 50 characters")
    private String passportNumber;

    private LocalDate passportExpiry;

    @Size(max = 100, message = "Passport country must not exceed 100 characters")
    private String passportCountry;

    @Size(max = 255, message = "Address line 1 must not exceed 255 characters")
    private String addressLine1;

    @Size(max = 255, message = "Address line 2 must not exceed 255 characters")
    private String addressLine2;

    @Size(max = 100, message = "City must not exceed 100 characters")
    private String city;

    @Size(max = 100, message = "State must not exceed 100 characters")
    private String state;

    @Size(max = 20, message = "Postal code must not exceed 20 characters")
    private String postalCode;

    @Size(max = 100, message = "Country must not exceed 100 characters")
    private String country;

    @Size(max = 10, message = "Preferred language must not exceed 10 characters")
    private String preferredLanguage;

    @Size(min = 3, max = 3, message = "Preferred currency must be exactly 3 characters")
    private String preferredCurrency;

    private Boolean marketingOptIn;

    private Boolean smsNotifications;

    private Boolean emailNotifications;

    @Size(max = 50, message = "Frequent flyer number must not exceed 50 characters")
    private String frequentFlyerNumber;

    @Size(max = 100, message = "Frequent flyer program must not exceed 100 characters")
    private String frequentFlyerProgram;

    @Size(max = 50, message = "Known traveler number must not exceed 50 characters")
    private String knownTravelerNumber;

    @Size(max = 50, message = "Redress number must not exceed 50 characters")
    private String redressNumber;
}
