package com.airline.booking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * DTO for passenger information
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PassengerDto {

    @NotBlank(message = "First name is required")
    private String firstName;

    @NotBlank(message = "Last name is required")
    private String lastName;

    @NotNull(message = "Date of birth is required")
    private LocalDate dateOfBirth;

    @NotBlank(message = "Passport number is required")
    private String passportNumber;

    @NotBlank(message = "Nationality is required")
    @Pattern(regexp = "[A-Z]{2}", message = "Nationality must be ISO 3166-1 alpha-2 code")
    private String nationality;

    private String seatPreference;

    private String mealPreference;

    // Response fields
    private String seatNumber;
    private String ticketNumber;
}
