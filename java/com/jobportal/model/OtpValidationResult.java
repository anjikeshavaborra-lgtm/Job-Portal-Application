package com.jobportal.model;

/**
 * Result of OTP validation operation.
 */
public class OtpValidationResult {

    private final boolean success;
    private final String message;
    private final String tokenId;

    private OtpValidationResult(boolean success, String message, String tokenId) {
        this.success = success;
        this.message = message;
        this.tokenId = tokenId;
    }

    public static OtpValidationResult success(String tokenId) {
        return new OtpValidationResult(true, "OTP validated successfully", tokenId);
    }

    public static OtpValidationResult failure(String message) {
        return new OtpValidationResult(false, message, null);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public String getTokenId() {
        return tokenId;
    }
}
