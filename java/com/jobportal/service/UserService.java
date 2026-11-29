package com.jobportal.service;

import com.jobportal.model.AppUser;
import com.jobportal.model.Role;
import com.jobportal.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Registers a new user. Throws IllegalArgumentException if email already exists.
     * @return User ID of the newly registered user
     */
    public Long register(String email, String rawPassword, String fullName, Role role) {
        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email already registered: " + email);
        }
        AppUser user = new AppUser();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setFullName(fullName);
        user.setRole(role);
        user = userRepository.save(user);
        return user.getId();
    }

    /**
     * Resets user password.
     * @param email User's email address
     * @param newPassword New password (plain text, will be encoded)
     */
    public void resetPassword(String email, String newPassword) {
        AppUser user = userRepository.findByEmail(email)
                .orElseThrow(() -> new com.jobportal.exception.EntityNotFoundException("User not found: " + email));
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    public AppUser findByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new com.jobportal.exception.EntityNotFoundException("User not found: " + email));
    }

    /**
     * Finds user ID by email address.
     * @param email User's email address
     * @return User ID
     */
    public Long findUserIdByEmail(String email) {
        AppUser user = userRepository.findByEmail(email)
                .orElseThrow(() -> new com.jobportal.exception.EntityNotFoundException("User not found: " + email));
        return user.getId();
    }

    /**
     * Saves a user entity.
     * @param user User to save
     * @return Saved user
     */
    public AppUser saveUser(AppUser user) {
        return userRepository.save(user);
    }
}
