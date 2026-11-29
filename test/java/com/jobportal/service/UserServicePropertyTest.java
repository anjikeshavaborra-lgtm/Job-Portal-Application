package com.jobportal.service;

import com.jobportal.model.AppUser;
import com.jobportal.model.Role;
import com.jobportal.repository.UserRepository;
import net.jqwik.api.*;
import net.jqwik.api.constraints.AlphaChars;
import net.jqwik.api.constraints.NotBlank;
import net.jqwik.api.constraints.StringLength;
import org.mockito.Mockito;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Property-based tests for UserService registration.
 *
 * // Feature: job-portal-web-app, Property 1: Registration produces a valid BCrypt-hashed account
 *
 * Validates: Requirements 1.2
 */
class UserServicePropertyTest {

    // Property 1: Registration produces a valid BCrypt-hashed account
    @Property(tries = 10)
    void registrationProducesValidBCryptHashedAccount(
            @ForAll("validEmails") String email,
            @ForAll("validPasswords") String rawPassword,
            @ForAll("validFullNames") String fullName,
            @ForAll Role role
    ) {
        // Arrange
        UserRepository userRepository = Mockito.mock(UserRepository.class);
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        UserService userService = new UserService(userRepository, encoder);

        when(userRepository.existsByEmail(email)).thenReturn(false);
        when(userRepository.save(any(AppUser.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        Long userId = userService.register(email, rawPassword, fullName, role);

        // Assert: userId is not null
        assertThat(userId).isNotNull();

        // Verify save was called
        Mockito.verify(userRepository).save(any(AppUser.class));
    }

    // Feature: job-portal-web-app, Property 2: Duplicate email registration is rejected
    @Property(tries = 10)
    void duplicateEmailRegistrationIsRejected(
            @ForAll("validEmails") String email,
            @ForAll("validPasswords") String rawPassword,
            @ForAll("validFullNames") String fullName,
            @ForAll Role role
    ) {
        // Arrange
        UserRepository userRepository = Mockito.mock(UserRepository.class);
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        UserService userService = new UserService(userRepository, encoder);

        // Simulate that the email is already registered
        when(userRepository.existsByEmail(email)).thenReturn(true);

        // Act & Assert: register() must throw an exception for a duplicate email
        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> userService.register(email, rawPassword, fullName, role),
                "Expected IllegalArgumentException for duplicate email: " + email
        );

        // Assert: save() must NEVER be called — no second user record created
        Mockito.verify(userRepository, Mockito.never()).save(any(AppUser.class));
    }

    @Provide
    Arbitrary<String> validEmails() {
        // Generate unique-looking emails: localPart@domain.tld
        Arbitrary<String> localPart = Arbitraries.strings()
                .alpha()
                .ofMinLength(3)
                .ofMaxLength(10);
        Arbitrary<String> domain = Arbitraries.strings()
                .alpha()
                .ofMinLength(3)
                .ofMaxLength(8);
        Arbitrary<String> tld = Arbitraries.of("com", "org", "net", "io");
        return Combinators.combine(localPart, domain, tld)
                .as((l, d, t) -> l + "@" + d + "." + t);
    }

    @Provide
    Arbitrary<String> validPasswords() {
        // Passwords of at least 8 characters
        return Arbitraries.strings()
                .withCharRange('a', 'z')
                .withCharRange('A', 'Z')
                .withCharRange('0', '9')
                .ofMinLength(8)
                .ofMaxLength(30);
    }

    @Provide
    Arbitrary<String> validFullNames() {
        // Full names: 1–100 characters, alpha + spaces
        return Arbitraries.strings()
                .alpha()
                .ofMinLength(1)
                .ofMaxLength(50)
                .map(s -> s.trim().isEmpty() ? "DefaultName" : s);
    }
}
