package com.jobportal.service;

import com.jobportal.model.ContactType;
import com.jobportal.model.OtpToken;
import com.jobportal.model.OtpValidationResult;

/**
 * Service for managing OTP (One-Time Password) generation, validation, and verification.
 */
public interface OtpService {

    /**
     * Generates and sends OTP for user registration verification.
     * 
     * @param userId User identifier
     * @param phoneNumber Phone number to send OTP
     * @param email Email address to send OTP
     * @return OtpToken containing token ID and expiration time
     * @throws IllegalStateException if rate limit is exceeded
     */
    OtpToken generateRegistrationOtp(Long userId, String phoneNumber, String email);

    /**
     * Generates and sends OTP for password reset.
     * 
     * @param email User's registered email
     * @return OtpToken containing token ID and expiration time
     * @throws IllegalArgumentException if email is not found
     * @throws IllegalStateException if rate limit is exceeded
     */
    OtpToken generatePasswordResetOtp(String email);

    /**
     * Validates submitted OTP against stored token.
     * 
     * @param tokenId Token identifier
     * @param submittedOtp User-submitted OTP code
     * @return OtpValidationResult with success status and error message if failed
     */
    OtpValidationResult validateOtp(String tokenId, String submittedOtp);

    /**
     * Marks contact method as verified after successful OTP validation.
     * 
     * @param userId User identifier
     * @param contactType Type of contact (PHONE or EMAIL)
     */
    void markContactVerified(Long userId, ContactType contactType);

    /**
     * Checks if user has exceeded rate limit for OTP generation.
     * 
     * @param userId User identifier
     * @return true if rate limit exceeded
     */
    boolean isRateLimitExceeded(Long userId);
}
