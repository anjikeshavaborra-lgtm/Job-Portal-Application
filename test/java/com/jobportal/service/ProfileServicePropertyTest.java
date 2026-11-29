package com.jobportal.service;

import com.jobportal.model.AppUser;
import com.jobportal.model.Role;
import com.jobportal.model.StudentProfile;
import com.jobportal.repository.StudentProfileRepository;
import com.jobportal.repository.UserRepository;
import net.jqwik.api.*;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Property-based tests for ProfileService.
 *
 * // Feature: job-portal-web-app, Property 6: Valid profile updates are persisted correctly
 *
 * Validates: Requirements 3.2
 */
class ProfileServicePropertyTest {

    // Feature: job-portal-web-app, Property 6: Valid profile updates are persisted correctly
    @Property(tries = 10)
    void validProfileUpdatesArePersistedCorrectly(
            @ForAll("validFullNames") String fullName,
            @ForAll("validSkills") String skills
    ) {
        // Arrange
        StudentProfileRepository profileRepository = Mockito.mock(StudentProfileRepository.class);
        UserRepository userRepository = Mockito.mock(UserRepository.class);
        ProfileService profileService = new ProfileService(profileRepository, userRepository);

        AppUser user = new AppUser();
        user.setId(1L);
        user.setEmail("student@example.com");
        user.setPasswordHash("$2a$10$hashedpassword");
        user.setFullName("Original Name");
        user.setRole(Role.STUDENT);

        StudentProfile existingProfile = new StudentProfile();
        existingProfile.setId(1L);
        existingProfile.setUser(user);
        existingProfile.setSkills("old skills");

        // Mock repository: findByUser returns existing profile, save returns the saved object
        when(profileRepository.findByUser(user)).thenReturn(Optional.of(existingProfile));
        when(userRepository.save(any(AppUser.class))).thenAnswer(inv -> inv.getArgument(0));

        ArgumentCaptor<StudentProfile> profileCaptor = ArgumentCaptor.forClass(StudentProfile.class);
        when(profileRepository.save(profileCaptor.capture())).thenAnswer(inv -> inv.getArgument(0));

        // Act
        StudentProfile result = profileService.updateProfile(user, fullName, skills);

        // Assert: save() was called exactly once on the profile repository
        Mockito.verify(profileRepository, Mockito.times(1)).save(any(StudentProfile.class));

        // Assert: the saved profile has exactly the submitted skills value
        StudentProfile savedProfile = profileCaptor.getValue();
        assertThat(savedProfile.getSkills())
                .as("Persisted skills must exactly match submitted skills")
                .isEqualTo(skills);

        // Assert: the user's fullName was updated to exactly the submitted value
        assertThat(user.getFullName())
                .as("User fullName must be updated to exactly the submitted fullName")
                .isEqualTo(fullName);

        // Assert: the returned profile reflects the submitted skills
        assertThat(result.getSkills())
                .as("Returned profile skills must match submitted skills")
                .isEqualTo(skills);
    }

    // Feature: job-portal-web-app, Property 7: Invalid profile names are rejected without persistence
    @Property(tries = 10)
    void invalidProfileNamesAreRejectedWithoutPersistence(
            @ForAll("invalidFullNames") String fullName,
            @ForAll("validSkills") String skills
    ) {
        // Validates: Requirements 3.3

        // Arrange
        StudentProfileRepository profileRepository = Mockito.mock(StudentProfileRepository.class);
        UserRepository userRepository = Mockito.mock(UserRepository.class);
        ProfileService profileService = new ProfileService(profileRepository, userRepository);

        AppUser user = new AppUser();
        user.setId(1L);
        user.setEmail("student@example.com");
        user.setPasswordHash("$2a$10$hashedpassword");
        user.setFullName("Original Name");
        user.setRole(Role.STUDENT);

        // Act & Assert: updateProfile() must throw an exception for names > 100 chars
        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> profileService.updateProfile(user, fullName, skills),
                "Expected IllegalArgumentException for fullName length > 100"
        );

        // Assert: profileRepository.save() is NEVER called
        Mockito.verify(profileRepository, Mockito.never()).save(any(StudentProfile.class));
    }

    @Provide
    Arbitrary<String> invalidFullNames() {
        // Full names exceeding 100 characters
        return Arbitraries.strings()
                .alpha()
                .ofMinLength(101)
                .ofMaxLength(300);
    }

    @Provide
    Arbitrary<String> validFullNames() {
        // Full names: 1–100 characters
        return Arbitraries.strings()
                .alpha()
                .ofMinLength(1)
                .ofMaxLength(100)
                .map(s -> s.trim().isEmpty() ? "ValidName" : s);
    }

    @Provide
    Arbitrary<String> validSkills() {
        // Skills: 0–500 characters (nullable allowed, but we test empty string and non-empty)
        return Arbitraries.strings()
                .withCharRange('a', 'z')
                .withCharRange('A', 'Z')
                .withCharRange('0', '9')
                .withChars(" ,.")
                .ofMinLength(0)
                .ofMaxLength(500);
    }
}
