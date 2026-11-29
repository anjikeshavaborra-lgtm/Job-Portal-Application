package com.jobportal.service;

import com.jobportal.model.*;
import com.jobportal.repository.OtpTokenRepository;
import com.jobportal.repository.UserRepository;
import com.jobportal.util.SecureRandomGenerator;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Implementation of OTP service for user verification.
 */
@Service
public class OtpServiceImpl implements OtpService {

    private final OtpTokenRepository otpTokenRepository;
    private final UserRepository userRepository;
    private final SecureRandomGenerator randomGenerator;
    private final ApiGateway apiGateway;
    private final BCryptPasswordEncoder passwordEncoder;

    // Configuration constants
    private static final int REGISTRATION_EXPIRY_MINUTES = 10;
    private static final int PASSWORD_RESET_EXPIRY_MINUTES = 15;
    private static final int MAX_ATTEMPTS = 3;
    private static final int RATE_LIMIT_HOURS = 1;
    private static final int MAX_REQUESTS_PER_HOUR = 5;

    public OtpServiceImpl(OtpTokenRepository otpTokenRepository,
                          UserRepository userRepository,
                          SecureRandomGenerator randomGenerator,
                          ApiGateway apiGateway) {
        this.otpTokenRepository = otpTokenRepository;
        this.userRepository = userRepository;
        this.randomGenerator = randomGenerator;
        this.apiGateway = apiGateway;
        this.passwordEncoder = new BCryptPasswordEncoder();
    }

    @Override
    @Transactional
    public OtpToken generateRegistrationOtp(Long userId, String phoneNumber, String email) {
        // Check rate limit
        if (isRateLimitExceeded(userId)) {
            throw new IllegalStateException("OTP generation rate limit exceeded. Please try again later.");
        }

        AppUser user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        // Generate OTP code
        String otpCode = randomGenerator.generateOtpCode();
        String otpHash = passwordEncoder.encode(otpCode);

        // Create OTP token
        OtpToken token = new OtpToken();
        token.setUser(user);
        token.setOtpHash(otpHash);
        token.setPurpose(OtpPurpose.REGISTRATION);
        token.setCreatedAt(LocalDateTime.now());
        token.setExpiresAt(LocalDateTime.now().plusMinutes(REGISTRATION_EXPIRY_MINUTES));
        token.setAttemptCount(0);
        token.setValidated(false);
        token.setInvalidated(false);

        token = otpTokenRepository.save(token);

        // Send OTP via SMS and email
        sendOtpViaSms(phoneNumber, otpCode, REGISTRATION_EXPIRY_MINUTES);
        sendOtpViaEmail(email, otpCode, REGISTRATION_EXPIRY_MINUTES);

        return token;
    }

    @Override
    @Transactional
    public OtpToken generatePasswordResetOtp(String email) {
        AppUser user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Email address not found"));

        // Check rate limit
        if (isRateLimitExceeded(user.getId())) {
            throw new IllegalStateException("Password reset rate limit exceeded. Please try again later.");
        }

        // Generate OTP code
        String otpCode = randomGenerator.generateOtpCode();
        String otpHash = passwordEncoder.encode(otpCode);

        // Create OTP token
        OtpToken token = new OtpToken();
        token.setUser(user);
        token.setOtpHash(otpHash);
        token.setPurpose(OtpPurpose.PASSWORD_RESET);
        token.setCreatedAt(LocalDateTime.now());
        token.setExpiresAt(LocalDateTime.now().plusMinutes(PASSWORD_RESET_EXPIRY_MINUTES));
        token.setAttemptCount(0);
        token.setValidated(false);
        token.setInvalidated(false);

        token = otpTokenRepository.save(token);

        // Send OTP via SMS and email
        if (user.getPhoneNumber() != null && !user.getPhoneNumber().isEmpty()) {
            sendOtpViaSms(user.getPhoneNumber(), otpCode, PASSWORD_RESET_EXPIRY_MINUTES);
        }
        sendOtpViaEmail(email, otpCode, PASSWORD_RESET_EXPIRY_MINUTES);

        return token;
    }

    @Override
    @Transactional
    public OtpValidationResult validateOtp(String tokenId, String submittedOtp) {
        Optional<OtpToken> tokenOpt = otpTokenRepository.findById(tokenId);

        if (tokenOpt.isEmpty()) {
            return OtpValidationResult.failure("Invalid or expired verification token.");
        }

        OtpToken token = tokenOpt.get();

        // Check if token is already invalidated
        if (token.isInvalidated()) {
            return OtpValidationResult.failure("This verification code has already been used.");
        }

        // Check if token has expired
        if (LocalDateTime.now().isAfter(token.getExpiresAt())) {
            return OtpValidationResult.failure("OTP has expired. Please request a new code.");
        }

        // Check if max attempts exceeded
        if (token.getAttemptCount() >= MAX_ATTEMPTS) {
            return OtpValidationResult.failure("Maximum verification attempts exceeded. Please request a new code.");
        }

        // Increment attempt count
        token.setAttemptCount(token.getAttemptCount() + 1);
        otpTokenRepository.save(token);

        // Validate OTP code
        if (!passwordEncoder.matches(submittedOtp, token.getOtpHash())) {
            int remainingAttempts = MAX_ATTEMPTS - token.getAttemptCount();
            return OtpValidationResult.failure(
                "Invalid OTP code. " + remainingAttempts + " attempts remaining.");
        }

        // Mark token as validated
        token.setValidated(true);
        otpTokenRepository.save(token);

        return OtpValidationResult.success(tokenId);
    }

    @Override
    @Transactional
    public void markContactVerified(Long userId, ContactType contactType) {
        AppUser user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        LocalDateTime now = LocalDateTime.now();

        if (contactType == ContactType.EMAIL) {
            user.setEmailVerified(true);
            user.setEmailVerifiedAt(now);
        } else if (contactType == ContactType.PHONE) {
            user.setPhoneVerified(true);
            user.setPhoneVerifiedAt(now);
        }

        userRepository.save(user);
    }

    @Override
    public boolean isRateLimitExceeded(Long userId) {
        LocalDateTime cutoffTime = LocalDateTime.now().minusHours(RATE_LIMIT_HOURS);
        long recentRequestCount = otpTokenRepository.countByUserIdAndCreatedAtAfter(userId, cutoffTime);
        return recentRequestCount >= MAX_REQUESTS_PER_HOUR;
    }

    private void sendOtpViaSms(String phoneNumber, String otpCode, int expiryMinutes) {
        try {
            String message = String.format("Your verification code is: %s. Valid for %d minutes.", 
                otpCode, expiryMinutes);
            apiGateway.sendSms(phoneNumber, message);
        } catch (Exception e) {
            // Log error but don't fail the OTP generation
            System.err.println("Failed to send SMS: " + e.getMessage());
        }
    }

    private void sendOtpViaEmail(String email, String otpCode, int expiryMinutes) {
        try {
            EmailRequest emailRequest = new EmailRequest();
            emailRequest.setTo(email);
            emailRequest.setSubject("Your Verification Code");
            emailRequest.setBody(String.format(
                "Your verification code is: %s\n\nThis code will expire in %d minutes.\n\n" +
                "If you did not request this code, please ignore this email.",
                otpCode, expiryMinutes
            ));
            apiGateway.sendEmail(emailRequest);
        } catch (Exception e) {
            // Log error but don't fail the OTP generation
            System.err.println("Failed to send email: " + e.getMessage());
        }
    }
}
