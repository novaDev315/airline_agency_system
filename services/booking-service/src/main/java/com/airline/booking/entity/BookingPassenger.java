package com.airline.booking.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Passenger details associated with a booking
 */
@Entity
@Table(name = "booking_passengers", indexes = {
    @Index(name = "idx_booking_passenger_booking_id", columnList = "booking_id")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingPassenger {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * Associated booking
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    /**
     * Passenger first name
     */
    @Column(name = "first_name", nullable = false)
    private String firstName;

    /**
     * Passenger last name
     */
    @Column(name = "last_name", nullable = false)
    private String lastName;

    /**
     * Date of birth
     */
    @Column(name = "date_of_birth", nullable = false)
    private LocalDate dateOfBirth;

    /**
     * Passport number
     */
    @Column(name = "passport_number", nullable = false)
    private String passportNumber;

    /**
     * Nationality (ISO 3166-1 alpha-2)
     */
    @Column(name = "nationality", nullable = false, length = 2)
    private String nationality;

    /**
     * Seat preference (e.g., WINDOW, AISLE, MIDDLE)
     */
    @Column(name = "seat_preference")
    private String seatPreference;

    /**
     * Meal preference (e.g., VGML, HNML, MOML)
     */
    @Column(name = "meal_preference")
    private String mealPreference;

    /**
     * Assigned seat number (set after confirmation)
     */
    @Column(name = "seat_number")
    private String seatNumber;

    /**
     * E-ticket number (set after ticketing)
     */
    @Column(name = "ticket_number")
    private String ticketNumber;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Helper method to get full name
     */
    public String getFullName() {
        return firstName + " " + lastName;
    }
}
