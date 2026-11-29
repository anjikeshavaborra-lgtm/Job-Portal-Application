package com.jobportal.util;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * Utility class for generating cryptographically secure random values.
 * Used primarily for OTP code generation.
 */
@Component
public class SecureRandomGenerator {

    private final SecureRandom secureRandom;

    public SecureRandomGenerator() {
        this.secureRandom = new SecureRandom();
    }

    /**
     * Generates a 6-digit OTP code.
     * 
     * @return A string containing a 6-digit numeric code
     */
    public String generateOtpCode() {
        // Generate a random number between 100000 and 999999
        int code = 100000 + secureRandom.nextInt(900000);
        return String.valueOf(code);
    }

    /**
     * Generates a random number within the specified range.
     * 
     * @param min Minimum value (inclusive)
     * @param max Maximum value (exclusive)
     * @return Random integer between min and max
     */
    public int generateRandomInt(int min, int max) {
        return min + secureRandom.nextInt(max - min);
    }
}
