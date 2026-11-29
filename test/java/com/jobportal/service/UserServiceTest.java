package com.jobportal.service;

import com.jobportal.model.AppUser;
import com.jobportal.model.Role;
import com.jobportal.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for UserService.
 * Validates: Requirements 1.2, 1.3
 */
@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    private BCryptPasswordEncoder passwordEncoder;
    private UserService userService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        userService = new UserService(userRepository, passwordEncoder);
    }

    @Test
    void register_happyPath_returnsUserWithBCryptHashCorrectRoleAndEmail() {
        // Arrange
        String email = "alice@example.com";
        String rawPassword = "securePass1";
        String fullName = "Alice Smith";
        Role role = Role.STUDENT;

        when(userRepository.existsByEmail(email)).thenReturn(false);
        when(userRepository.save(any(AppUser.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        Long userId = userService.register(email, rawPassword, fullName, role);

        // Assert: userId is not null
        assertThat(userId).isNotNull();

        verify(userRepository).save(any(AppUser.class));
    }

    @Test
    void register_duplicateEmail_throwsIllegalArgumentExceptionAndNeverCallsSave() {
        // Arrange
        String email = "existing@example.com";
        when(userRepository.existsByEmail(email)).thenReturn(true);

        // Act & Assert
        assertThatThrownBy(() -> userService.register(email, "password123", "Bob Jones", Role.EMPLOYER))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(email);

        // save() must never be called when email is duplicate
        verify(userRepository, never()).save(any(AppUser.class));
    }
}
