package com.airline.user.mapper;

import com.airline.user.dto.RegisterRequest;
import com.airline.user.dto.UpdateProfileRequest;
import com.airline.user.dto.UserDto;
import com.airline.user.entity.User;
import com.airline.user.entity.UserProfile;
import org.mapstruct.*;

/**
 * MapStruct mapper for converting between User entities and DTOs.
 */
@Mapper(
    componentModel = "spring",
    nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE,
    unmappedTargetPolicy = ReportingPolicy.IGNORE
)
public interface UserMapper {

    /**
     * Maps User entity to UserDto.
     * Includes profile fields if profile is present.
     *
     * @param user the user entity
     * @return the user DTO
     */
    @Mapping(target = "fullName", expression = "java(user.getFullName())")
    @Mapping(target = "phoneNumber", source = "profile.phoneNumber")
    @Mapping(target = "dateOfBirth", source = "profile.dateOfBirth")
    @Mapping(target = "gender", source = "profile.gender")
    @Mapping(target = "nationality", source = "profile.nationality")
    @Mapping(target = "passportNumber", source = "profile.passportNumber")
    @Mapping(target = "passportExpiry", source = "profile.passportExpiry")
    @Mapping(target = "passportCountry", source = "profile.passportCountry")
    @Mapping(target = "addressLine1", source = "profile.addressLine1")
    @Mapping(target = "addressLine2", source = "profile.addressLine2")
    @Mapping(target = "city", source = "profile.city")
    @Mapping(target = "state", source = "profile.state")
    @Mapping(target = "postalCode", source = "profile.postalCode")
    @Mapping(target = "country", source = "profile.country")
    @Mapping(target = "preferredLanguage", source = "profile.preferredLanguage")
    @Mapping(target = "preferredCurrency", source = "profile.preferredCurrency")
    @Mapping(target = "marketingOptIn", source = "profile.marketingOptIn")
    @Mapping(target = "smsNotifications", source = "profile.smsNotifications")
    @Mapping(target = "emailNotifications", source = "profile.emailNotifications")
    @Mapping(target = "frequentFlyerNumber", source = "profile.frequentFlyerNumber")
    @Mapping(target = "frequentFlyerProgram", source = "profile.frequentFlyerProgram")
    @Mapping(target = "knownTravelerNumber", source = "profile.knownTravelerNumber")
    @Mapping(target = "redressNumber", source = "profile.redressNumber")
    UserDto toDto(User user);

    /**
     * Maps User entity to basic UserDto (without profile details).
     *
     * @param user the user entity
     * @return the basic user DTO
     */
    @Mapping(target = "fullName", expression = "java(user.getFullName())")
    @Mapping(target = "phoneNumber", ignore = true)
    @Mapping(target = "dateOfBirth", ignore = true)
    @Mapping(target = "gender", ignore = true)
    @Mapping(target = "nationality", ignore = true)
    @Mapping(target = "passportNumber", ignore = true)
    @Mapping(target = "passportExpiry", ignore = true)
    @Mapping(target = "passportCountry", ignore = true)
    @Mapping(target = "addressLine1", ignore = true)
    @Mapping(target = "addressLine2", ignore = true)
    @Mapping(target = "city", ignore = true)
    @Mapping(target = "state", ignore = true)
    @Mapping(target = "postalCode", ignore = true)
    @Mapping(target = "country", ignore = true)
    @Mapping(target = "preferredLanguage", ignore = true)
    @Mapping(target = "preferredCurrency", ignore = true)
    @Mapping(target = "marketingOptIn", ignore = true)
    @Mapping(target = "smsNotifications", ignore = true)
    @Mapping(target = "emailNotifications", ignore = true)
    @Mapping(target = "frequentFlyerNumber", ignore = true)
    @Mapping(target = "frequentFlyerProgram", ignore = true)
    @Mapping(target = "knownTravelerNumber", ignore = true)
    @Mapping(target = "redressNumber", ignore = true)
    UserDto toBasicDto(User user);

    /**
     * Creates a new User entity from RegisterRequest.
     *
     * @param request the registration request
     * @return new User entity (without password hash)
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "passwordHash", ignore = true)
    @Mapping(target = "role", ignore = true)
    @Mapping(target = "emailVerified", ignore = true)
    @Mapping(target = "emailVerificationToken", ignore = true)
    @Mapping(target = "emailVerificationTokenExpiry", ignore = true)
    @Mapping(target = "passwordResetToken", ignore = true)
    @Mapping(target = "passwordResetTokenExpiry", ignore = true)
    @Mapping(target = "accountLocked", ignore = true)
    @Mapping(target = "failedLoginAttempts", ignore = true)
    @Mapping(target = "lastLoginAt", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "profile", ignore = true)
    User toEntity(RegisterRequest request);

    /**
     * Updates User entity fields from UpdateProfileRequest.
     *
     * @param request the update request
     * @param user the existing user entity
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "email", ignore = true)
    @Mapping(target = "passwordHash", ignore = true)
    @Mapping(target = "role", ignore = true)
    @Mapping(target = "emailVerified", ignore = true)
    @Mapping(target = "emailVerificationToken", ignore = true)
    @Mapping(target = "emailVerificationTokenExpiry", ignore = true)
    @Mapping(target = "passwordResetToken", ignore = true)
    @Mapping(target = "passwordResetTokenExpiry", ignore = true)
    @Mapping(target = "accountLocked", ignore = true)
    @Mapping(target = "failedLoginAttempts", ignore = true)
    @Mapping(target = "lastLoginAt", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "profile", ignore = true)
    void updateUserFromRequest(UpdateProfileRequest request, @MappingTarget User user);

    /**
     * Updates UserProfile entity fields from UpdateProfileRequest.
     *
     * @param request the update request
     * @param profile the existing profile entity
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateProfileFromRequest(UpdateProfileRequest request, @MappingTarget UserProfile profile);
}
