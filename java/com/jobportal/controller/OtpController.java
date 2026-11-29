package com.jobportal.controller;

import com.jobportal.model.OtpToken;
import com.jobportal.model.OtpValidationResult;
import com.jobportal.service.OtpService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * REST controller for OTP generation and validation endpoints.
 */
@RestController
@RequestMapping("/api/otp")
public class OtpController {

    private final OtpService otpService;

    public OtpController(OtpService otpService) {
        this.otpService = otpService;
    }

    /**
     * Generates OTP for user registration.
     * POST /api/otp/generate/registration
     */
    @PostMapping("/generate/registration")
    public ResponseEntity<Map<String, Object>> generateRegistrationOtp(
            @Valid @RequestBody RegistrationOtpRequest request) {
        
        try {
            OtpToken token = otpService.generateRegistrationOtp(
                    request.getUserId(),
                    request.getPhoneNumber(),
                    request.getEmail()
            );

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("tokenId", token.getId());
            response.put("expiresAt", token.getExpiresAt());
            response.put("message", "OTP sent successfully to your email and phone");

            return ResponseEntity.ok(response);
        } catch (IllegalStateException e) {
            // Rate limit exceeded
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(response);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("error", "Failed to generate OTP. Please try again.");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Generates OTP for password reset.
     * POST /api/otp/generate/password-reset
     */
    @PostMapping("/generate/password-reset")
    public ResponseEntity<Map<String, Object>> generatePasswordResetOtp(
            @Valid @RequestBody PasswordResetOtpRequest request) {
        
        try {
            OtpToken token = otpService.generatePasswordResetOtp(request.getEmail());

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("tokenId", token.getId());
            response.put("expiresAt", token.getExpiresAt());
            response.put("message", "Password reset code sent to your email and phone");

            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            // Email not found
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("error", "Email address not found");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        } catch (IllegalStateException e) {
            // Rate limit exceeded
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(response);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("error", "Failed to generate password reset code. Please try again.");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Validates OTP code.
     * POST /api/otp/validate
     */
    @PostMapping("/validate")
    public ResponseEntity<Map<String, Object>> validateOtp(
            @Valid @RequestBody OtpValidationRequest request) {
        
        try {
            OtpValidationResult result = otpService.validateOtp(
                    request.getTokenId(),
                    request.getOtpCode()
            );

            Map<String, Object> response = new HashMap<>();
            response.put("success", result.isSuccess());
            response.put("message", result.getMessage());

            if (result.isSuccess()) {
                return ResponseEntity.ok(response);
            } else {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
            }
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("error", "Validation failed. Please try again.");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Request DTO for registration OTP generation.
     */
    public static class RegistrationOtpRequest {
        @NotNull(message = "User ID is required")
        private Long userId;

        @NotBlank(message = "Phone number is required")
        private String phoneNumber;

        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        private String email;

        public Long getUserId() {
            return userId;
        }

        public void setUserId(Long userId) {
            this.userId = userId;
        }

        public String getPhoneNumber() {
            return phoneNumber;
        }

        public void setPhoneNumber(String phoneNumber) {
            this.phoneNumber = phoneNumber;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }
    }

    /**
     * Request DTO for password reset OTP generation.
     */
    public static class PasswordResetOtpRequest {
        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        private String email;

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }
    }

    /**
     * Request DTO for OTP validation.
     */
    public static class OtpValidationRequest {
        @NotBlank(message = "Token ID is required")
        private String tokenId;

        @NotBlank(message = "OTP code is required")
        private String otpCode;

        public String getTokenId() {
            return tokenId;
        }

        public void setTokenId(String tokenId) {
            this.tokenId = tokenId;
        }

        public String getOtpCode() {
            return otpCode;
        }

        public void setOtpCode(String otpCode) {
            this.otpCode = otpCode;
        }
    }
}
