package com.jobportal.controller;

import com.jobportal.model.ContactType;
import com.jobportal.model.OtpToken;
import com.jobportal.model.OtpValidationResult;
import com.jobportal.service.OtpService;
import com.jobportal.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/auth")
public class AuthController {

    private final UserService userService;
    private final OtpService otpService;

    public AuthController(UserService userService, OtpService otpService) {
        this.userService = userService;
        this.otpService = otpService;
    }

    @GetMapping("/register")
    public String showRegisterForm(Model model) {
        model.addAttribute("registrationForm", new RegistrationForm());
        return "auth/register";
    }

    @PostMapping("/register")
    public String processRegister(
            @Valid @ModelAttribute("registrationForm") RegistrationForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return "auth/register";
        }

        try {
            // Create user account (initially unverified)
            Long userId = userService.register(form.getEmail(), form.getPassword(), form.getFullName(), form.getRole());
            
            // Generate and send OTP for verification
            OtpToken token = otpService.generateRegistrationOtp(userId, form.getPhoneNumber(), form.getEmail());
            
            // Redirect to OTP verification page
            redirectAttributes.addFlashAttribute("tokenId", token.getId());
            redirectAttributes.addFlashAttribute("email", form.getEmail());
            redirectAttributes.addFlashAttribute("userId", userId);
            return "redirect:/auth/verify-otp";
            
        } catch (IllegalArgumentException e) {
            bindingResult.rejectValue("email", "email.duplicate", "Email is already registered");
            return "auth/register";
        } catch (IllegalStateException e) {
            // Rate limit exceeded
            bindingResult.reject("rate.limit", e.getMessage());
            return "auth/register";
        }
    }

    @GetMapping("/verify-otp")
    public String showOtpVerificationForm(Model model) {
        if (!model.containsAttribute("tokenId")) {
            return "redirect:/auth/register";
        }
        model.addAttribute("otpForm", new OtpVerificationForm());
        return "auth/verify-otp";
    }

    @PostMapping("/verify-otp")
    public String processOtpVerification(
            @Valid @ModelAttribute("otpForm") OtpVerificationForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Model model) {

        if (bindingResult.hasErrors()) {
            return "auth/verify-otp";
        }

        try {
            OtpValidationResult result = otpService.validateOtp(form.getTokenId(), form.getOtpCode());
            
            if (result.isSuccess()) {
                // Mark email and phone as verified
                otpService.markContactVerified(form.getUserId(), ContactType.EMAIL);
                if (form.getPhoneNumber() != null && !form.getPhoneNumber().isEmpty()) {
                    otpService.markContactVerified(form.getUserId(), ContactType.PHONE);
                }
                
                redirectAttributes.addFlashAttribute("verified", true);
                return "redirect:/auth/login?verified=true";
            } else {
                model.addAttribute("error", result.getMessage());
                model.addAttribute("tokenId", form.getTokenId());
                model.addAttribute("userId", form.getUserId());
                return "auth/verify-otp";
            }
        } catch (Exception e) {
            model.addAttribute("error", "Verification failed. Please try again.");
            model.addAttribute("tokenId", form.getTokenId());
            model.addAttribute("userId", form.getUserId());
            return "auth/verify-otp";
        }
    }

    @GetMapping("/forgot-password")
    public String showForgotPasswordForm(Model model) {
        model.addAttribute("forgotPasswordForm", new ForgotPasswordForm());
        return "auth/forgot-password";
    }

    @PostMapping("/forgot-password")
    public String processForgotPassword(
            @Valid @ModelAttribute("forgotPasswordForm") ForgotPasswordForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Model model) {

        if (bindingResult.hasErrors()) {
            return "auth/forgot-password";
        }

        try {
            OtpToken token = otpService.generatePasswordResetOtp(form.getEmail());
            
            redirectAttributes.addFlashAttribute("tokenId", token.getId());
            redirectAttributes.addFlashAttribute("email", form.getEmail());
            return "redirect:/auth/reset-password";
            
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", "Email address not found");
            return "auth/forgot-password";
        } catch (IllegalStateException e) {
            model.addAttribute("error", e.getMessage());
            return "auth/forgot-password";
        }
    }

    @GetMapping("/reset-password")
    public String showResetPasswordForm(Model model) {
        if (!model.containsAttribute("tokenId")) {
            return "redirect:/auth/forgot-password";
        }
        model.addAttribute("resetPasswordForm", new ResetPasswordForm());
        return "auth/reset-password";
    }

    @PostMapping("/reset-password")
    public String processResetPassword(
            @Valid @ModelAttribute("resetPasswordForm") ResetPasswordForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Model model) {

        if (bindingResult.hasErrors()) {
            return "auth/reset-password";
        }

        try {
            // Validate OTP
            OtpValidationResult result = otpService.validateOtp(form.getTokenId(), form.getOtpCode());
            
            if (result.isSuccess()) {
                // Reset password
                userService.resetPassword(form.getEmail(), form.getNewPassword());
                
                redirectAttributes.addFlashAttribute("passwordReset", true);
                return "redirect:/auth/login?passwordReset=true";
            } else {
                model.addAttribute("error", result.getMessage());
                model.addAttribute("tokenId", form.getTokenId());
                model.addAttribute("email", form.getEmail());
                return "auth/reset-password";
            }
        } catch (Exception e) {
            model.addAttribute("error", "Password reset failed. Please try again.");
            model.addAttribute("tokenId", form.getTokenId());
            model.addAttribute("email", form.getEmail());
            return "auth/reset-password";
        }
    }

    @GetMapping("/login")
    public String showLoginForm() {
        return "auth/login";
    }

    @GetMapping("/resend-otp")
    public String resendOtp(
            @RequestParam("email") String email,
            RedirectAttributes redirectAttributes) {
        
        try {
            // Find user by email
            Long userId = userService.findUserIdByEmail(email);
            
            // Generate new OTP
            OtpToken token = otpService.generateRegistrationOtp(userId, null, email);
            
            // Redirect back to verification page
            redirectAttributes.addFlashAttribute("tokenId", token.getId());
            redirectAttributes.addFlashAttribute("email", email);
            redirectAttributes.addFlashAttribute("userId", userId);
            redirectAttributes.addFlashAttribute("success", "A new verification code has been sent to your email.");
            return "redirect:/auth/verify-otp";
            
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to resend code. Please try again.");
            redirectAttributes.addFlashAttribute("email", email);
            return "redirect:/auth/verify-otp";
        }
    }

    /**
     * Form for OTP verification.
     */
    public static class OtpVerificationForm {
        @NotBlank(message = "Token ID is required")
        private String tokenId;

        @NotBlank(message = "OTP code is required")
        private String otpCode;

        private Long userId;
        private String phoneNumber;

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
    }

    /**
     * Form for forgot password request.
     */
    public static class ForgotPasswordForm {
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
     * Form for password reset with OTP.
     */
    public static class ResetPasswordForm {
        @NotBlank(message = "Token ID is required")
        private String tokenId;

        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        private String email;

        @NotBlank(message = "OTP code is required")
        private String otpCode;

        @NotBlank(message = "New password is required")
        private String newPassword;

        public String getTokenId() {
            return tokenId;
        }

        public void setTokenId(String tokenId) {
            this.tokenId = tokenId;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getOtpCode() {
            return otpCode;
        }

        public void setOtpCode(String otpCode) {
            this.otpCode = otpCode;
        }

        public String getNewPassword() {
            return newPassword;
        }

        public void setNewPassword(String newPassword) {
            this.newPassword = newPassword;
        }
    }
}
