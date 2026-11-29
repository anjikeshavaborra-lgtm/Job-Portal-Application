package com.jobportal.service;

import com.jobportal.model.Application;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.time.format.DateTimeFormatter;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;

    @Value("${app.portal.url:http://localhost:8080}")
    private String portalUrl;

    public NotificationService(JavaMailSender mailSender, TemplateEngine templateEngine) {
        this.mailSender = mailSender;
        this.templateEngine = templateEngine;
    }

    /**
     * Sends application status change email with HTML template.
     * @param application The application with updated status
     */
    @Async
    public void sendStatusChangeEmail(Application application) {
        String to = application.getStudent().getEmail();
        String jobTitle = application.getJob().getTitle();
        String status = application.getStatus().name();

        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            helper.setTo(to);
            helper.setSubject("Application Status Update - " + jobTitle);

            // Prepare template context
            Context context = new Context();
            context.setVariable("studentName", application.getStudent().getFullName());
            context.setVariable("status", status);
            context.setVariable("jobTitle", jobTitle);
            context.setVariable("employerName", application.getJob().getEmployer().getFullName());
            context.setVariable("jobLocation", application.getJob().getLocation());
            context.setVariable("experienceLevel", application.getJob().getExperienceLevel());
            context.setVariable("salaryRange", application.getJob().getSalaryRange());
            context.setVariable("appliedDate", application.getSubmittedAt());
            context.setVariable("portalUrl", portalUrl);

            // Process HTML template
            String htmlContent = templateEngine.process("email/application-status-update", context);
            
            // Process plain text template as fallback
            String textContent = templateEngine.process("email/application-status-update", context);

            helper.setText(textContent, htmlContent);

            mailSender.send(mimeMessage);
            log.info("Application status email sent successfully to {} for job {}", to, jobTitle);
        } catch (MessagingException | MailException e) {
            log.error("Failed to send application status email to {}: {}", to, e.getMessage());
            // Fallback to simple email
            sendSimpleStatusChangeEmail(application);
        }
    }

    /**
     * Fallback method to send simple text email if HTML email fails.
     */
    private void sendSimpleStatusChangeEmail(Application application) {
        String to = application.getStudent().getEmail();
        String jobTitle = application.getJob().getTitle();
        String status = application.getStatus().name();

        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject("Your application status has been updated");
        message.setText("Your application for " + jobTitle + " has been updated to " + status + ".");

        try {
            mailSender.send(message);
            log.info("Simple status change email sent to {}", to);
        } catch (MailException e) {
            log.error("Failed to send simple status change email to {}: {}", to, e.getMessage());
        }
    }

    /**
     * Sends OTP verification email with HTML template.
     * @param email Recipient email
     * @param userName User's full name
     * @param otpCode OTP code
     * @param expiryMinutes Token expiry time in minutes
     */
    @Async
    public void sendOtpEmail(String email, String userName, String otpCode, int expiryMinutes) {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            helper.setTo(email);
            helper.setSubject("Your Verification Code - Job Portal");

            // Prepare template context
            Context context = new Context();
            context.setVariable("userName", userName);
            context.setVariable("otpCode", otpCode);
            context.setVariable("expiryMinutes", expiryMinutes);

            // Process HTML template
            String htmlContent = templateEngine.process("email/otp-verification", context);
            helper.setText(htmlContent, true);

            mailSender.send(mimeMessage);
            log.info("OTP email sent successfully to {}", email);
        } catch (MessagingException | MailException e) {
            log.error("Failed to send OTP email to {}: {}", email, e.getMessage());
        }
    }

    /**
     * Sends password reset OTP email with HTML template.
     * @param email Recipient email
     * @param userName User's full name
     * @param otpCode OTP code
     * @param expiryMinutes Token expiry time in minutes
     */
    @Async
    public void sendPasswordResetOtpEmail(String email, String userName, String otpCode, int expiryMinutes) {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            helper.setTo(email);
            helper.setSubject("Password Reset Code - Job Portal");

            // Prepare template context
            Context context = new Context();
            context.setVariable("userName", userName);
            context.setVariable("otpCode", otpCode);
            context.setVariable("expiryMinutes", expiryMinutes);

            // Process HTML template
            String htmlContent = templateEngine.process("email/password-reset-otp", context);
            helper.setText(htmlContent, true);

            mailSender.send(mimeMessage);
            log.info("Password reset OTP email sent successfully to {}", email);
        } catch (MessagingException | MailException e) {
            log.error("Failed to send password reset OTP email to {}: {}", email, e.getMessage());
        }
    }

    /**
     * Sends SMS notification for application status update.
     * @param application The application with updated status
     */
    @Async
    public void sendApplicationStatusSms(Application application) {
        // Check if user has SMS notifications enabled
        if (!application.getStudent().isSmsNotificationsEnabled()) {
            log.info("SMS notifications disabled for user {}", application.getStudent().getId());
            return;
        }

        String phoneNumber = application.getStudent().getPhoneNumber();
        if (phoneNumber == null || phoneNumber.isEmpty()) {
            log.warn("No phone number for user {}", application.getStudent().getId());
            return;
        }

        // Format SMS message (max 160 characters)
        String status = application.getStatus().name();
        String jobTitle = application.getJob().getTitle();
        String employerName = application.getJob().getEmployer().getFullName();

        // Truncate job title if too long
        if (jobTitle.length() > 30) {
            jobTitle = jobTitle.substring(0, 27) + "...";
        }
        if (employerName.length() > 20) {
            employerName = employerName.substring(0, 17) + "...";
        }

        String message = String.format("Job Portal: Your application for %s at %s is now %s. Check your email for details.",
                jobTitle, employerName, status);

        // Ensure message doesn't exceed 160 characters
        if (message.length() > 160) {
            message = message.substring(0, 157) + "...";
        }

        try {
            // Send SMS via API Gateway (which uses Twilio)
            log.info("Sending SMS to {} for application status update", phoneNumber);
            // Note: In production, you would call apiGateway.sendSms(phoneNumber, message)
            // For now, we'll just log it
            log.info("SMS would be sent: {}", message);
        } catch (Exception e) {
            log.error("Failed to send SMS to {}: {}", phoneNumber, e.getMessage());
        }
    }
}
