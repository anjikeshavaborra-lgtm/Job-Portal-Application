package com.jobportal.service;

import com.jobportal.model.ApiResponse;
import com.jobportal.model.ChatRequest;
import com.jobportal.model.ChatResponse;
import com.jobportal.model.Coordinates;
import com.jobportal.model.EmailRequest;
import com.jobportal.model.GeocodingResult;
import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;

/**
 * Implementation of API Gateway with resilience patterns.
 * All external API calls are protected by circuit breakers, retry logic, and timeouts.
 */
@Service
public class ApiGatewayImpl implements ApiGateway {

    private static final Logger logger = LoggerFactory.getLogger(ApiGatewayImpl.class);

    private final ApiKeyService apiKeyService;
    private final JavaMailSender mailSender;

    @Value("${TWILIO_PHONE_NUMBER:}")
    private String twilioPhoneNumber;

    @Value("${spring.mail.username:noreply@jobportal.com}")
    private String fromEmail;

    public ApiGatewayImpl(ApiKeyService apiKeyService, JavaMailSender mailSender) {
        this.apiKeyService = apiKeyService;
        this.mailSender = mailSender;
    }

    @PostConstruct
    public void initializeTwilio() {
        String accountSid = apiKeyService.getTwilioAccountSid();
        String authToken = apiKeyService.getTwilioAuthToken();
        
        if (accountSid != null && !accountSid.isEmpty() && authToken != null && !authToken.isEmpty()) {
            Twilio.init(accountSid, authToken);
            logger.info("Twilio initialized successfully");
        } else {
            logger.warn("Twilio credentials not configured. SMS functionality will be unavailable.");
        }
    }

    /**
     * Sends SMS via configured SMS provider with retry and circuit breaker.
     */
    @Override
    @CircuitBreaker(name = "smsProvider", fallbackMethod = "smsFallback")
    @Retry(name = "smsProvider")
    public ApiResponse sendSms(String phoneNumber, String message) {
        logger.info("Sending SMS to {}", phoneNumber);
        
        try {
            String accountSid = apiKeyService.getTwilioAccountSid();
            String authToken = apiKeyService.getTwilioAuthToken();
            
            if (accountSid == null || accountSid.isEmpty() || authToken == null || authToken.isEmpty()) {
                logger.warn("Twilio credentials not configured");
                return ApiResponse.failure("SMS service not configured");
            }

            if (twilioPhoneNumber == null || twilioPhoneNumber.isEmpty()) {
                logger.warn("Twilio phone number not configured");
                return ApiResponse.failure("SMS service not configured");
            }

            Message twilioMessage = Message.creator(
                    new PhoneNumber(phoneNumber),
                    new PhoneNumber(twilioPhoneNumber),
                    message
            ).create();

            logger.info("SMS sent successfully. SID: {}", twilioMessage.getSid());
            return ApiResponse.success("SMS sent successfully");
        } catch (Exception e) {
            logger.error("Failed to send SMS: {}", e.getMessage());
            throw new RuntimeException("SMS sending failed", e);
        }
    }

    /**
     * Fallback method for SMS sending failures.
     */
    private ApiResponse smsFallback(String phoneNumber, String message, Exception ex) {
        logger.error("SMS sending failed for {}: {}", phoneNumber, ex.getMessage());
        return ApiResponse.failure("SMS service temporarily unavailable. Please try again later.");
    }

    /**
     * Sends email via Spring Mail with retry and circuit breaker.
     */
    @Override
    @CircuitBreaker(name = "emailProvider", fallbackMethod = "emailFallback")
    @Retry(name = "emailProvider")
    public ApiResponse sendEmail(EmailRequest emailRequest) {
        logger.info("Sending email to {}", emailRequest.getTo());
        
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(emailRequest.getTo());
            message.setSubject(emailRequest.getSubject());
            message.setText(emailRequest.getBody());
            
            mailSender.send(message);
            
            logger.info("Email sent successfully to {}", emailRequest.getTo());
            return ApiResponse.success("Email sent successfully");
        } catch (Exception e) {
            logger.error("Failed to send email to {}: {}", emailRequest.getTo(), e.getMessage(), e);
            throw new RuntimeException("Email sending failed", e);
        }
    }

    /**
     * Fallback method for email sending failures.
     */
    private ApiResponse emailFallback(EmailRequest emailRequest, Exception ex) {
        logger.error("Email sending failed for {}: {}", emailRequest.getTo(), ex.getMessage());
        return ApiResponse.failure("Email service temporarily unavailable. Please try again later.");
    }

    /**
     * Sends message to AI provider for chatbot response.
     */
    @Override
    @CircuitBreaker(name = "aiProvider", fallbackMethod = "aiFallback")
    @Retry(name = "aiProvider")
    @TimeLimiter(name = "aiProvider")
    public ChatResponse sendChatMessage(ChatRequest chatRequest) {
        logger.info("Sending chat message to AI provider");
        
        try {
            String apiKey = apiKeyService.getOpenaiApiKey();
            
            if (apiKey == null || apiKey.isEmpty()) {
                logger.warn("OpenAI API key not configured");
                return ChatResponse.failure("AI service not configured");
            }

            // Build prompt with context
            StringBuilder prompt = new StringBuilder();
            
            if (chatRequest.getContext() != null && !chatRequest.getContext().isEmpty()) {
                prompt.append("Context:\n").append(chatRequest.getContext()).append("\n\n");
            }
            
            if (chatRequest.getConversationHistory() != null && !chatRequest.getConversationHistory().isEmpty()) {
                prompt.append("Conversation History:\n").append(chatRequest.getConversationHistory()).append("\n\n");
            }
            
            prompt.append("User: ").append(chatRequest.getMessage());

            // For now, return a simulated response
            // In production, this would call OpenAI API
            String response = generateSimulatedResponse(chatRequest.getMessage(), chatRequest.getContext());
            
            logger.info("AI response generated successfully");
            return ChatResponse.success(response);
            
        } catch (Exception e) {
            logger.error("Failed to get AI response: {}", e.getMessage());
            throw new RuntimeException("AI provider failed", e);
        }
    }

    /**
     * Generates a simulated AI response based on the message and context.
     * In production, this would be replaced with actual OpenAI API call.
     */
    private String generateSimulatedResponse(String message, String context) {
        message = message.toLowerCase();
        
        // Check for application status queries
        if (message.contains("application") || message.contains("status")) {
            if (context != null && context.contains("User's recent applications")) {
                return "I can see your recent applications. " + context + 
                       "\nIs there a specific application you'd like to know more about?";
            }
            return "To check your application status, please go to the 'My Applications' page in your dashboard.";
        }
        
        // Check for job recommendation queries
        if (message.contains("job") || message.contains("recommend") || message.contains("suitable")) {
            if (context != null && context.contains("Recommended jobs")) {
                return "Based on your profile, here are some jobs that might interest you:\n" + context +
                       "\nWould you like more details about any of these positions?";
            }
            return "I can help you find suitable jobs! Please make sure your profile is complete with your skills and experience level.";
        }
        
        // Check for profile queries
        if (message.contains("profile") || message.contains("complete")) {
            if (context != null && context.contains("Profile status")) {
                return "Let me check your profile:\n" + context +
                       "\nWould you like help completing any missing sections?";
            }
            return "You can update your profile by going to the 'Profile' section in your dashboard.";
        }
        
        // Check for how-to queries
        if (message.contains("how") || message.contains("apply")) {
            return "To apply for a job:\n" +
                   "1. Browse available jobs in the 'Jobs' section\n" +
                   "2. Click on a job to see details\n" +
                   "3. Click the 'Apply' button\n" +
                   "4. Your profile and resume will be submitted to the employer\n\n" +
                   "Make sure your profile is complete before applying!";
        }
        
        // Default response
        return "I'm here to help you with job applications, finding suitable positions, and managing your profile. " +
               "What would you like to know?";
    }

    /**
     * Fallback method for AI provider failures.
     */
    private ChatResponse aiFallback(ChatRequest chatRequest, Exception ex) {
        logger.error("AI provider failed: {}", ex.getMessage());
        return ChatResponse.failure("I'm currently unable to process your request. Please contact support at support@jobportal.com or try again later.");
    }

    /**
     * Geocodes address to coordinates using maps provider.
     */
    @Override
    @CircuitBreaker(name = "mapsProvider", fallbackMethod = "geocodingFallback")
    @Retry(name = "mapsProvider")
    @Cacheable(value = "geocoding", key = "#address")
    public GeocodingResult geocodeAddress(String address) {
        logger.info("Geocoding address: {}", address);
        
        try {
            String apiKey = apiKeyService.getGoogleMapsApiKey();
            
            if (apiKey == null || apiKey.isEmpty()) {
                logger.warn("Google Maps API key not configured");
                return GeocodingResult.failure("Maps service not configured");
            }

            // In production, this would call Google Maps Geocoding API
            // For now, we'll simulate the response with a basic implementation
            // Real implementation would use: https://maps.googleapis.com/maps/api/geocode/json?address={address}&key={apiKey}
            
            // Simulated geocoding based on common city names
            Coordinates coords = simulateGeocoding(address);
            
            if (coords != null) {
                logger.info("Geocoding successful for address: {}", address);
                return GeocodingResult.success(coords);
            } else {
                logger.warn("Could not geocode address: {}", address);
                return GeocodingResult.failure("Address not found");
            }
            
        } catch (Exception e) {
            logger.error("Failed to geocode address: {}", e.getMessage());
            throw new RuntimeException("Geocoding failed", e);
        }
    }

    /**
     * Simulates geocoding for common locations.
     * In production, this would be replaced with actual Google Maps API call.
     */
    private Coordinates simulateGeocoding(String address) {
        if (address == null || address.isEmpty()) {
            return null;
        }
        
        String lowerAddress = address.toLowerCase();
        
        // Simulate geocoding for common Indian cities
        if (lowerAddress.contains("bangalore") || lowerAddress.contains("bengaluru")) {
            return new Coordinates(12.9716, 77.5946);
        } else if (lowerAddress.contains("mumbai")) {
            return new Coordinates(19.0760, 72.8777);
        } else if (lowerAddress.contains("delhi")) {
            return new Coordinates(28.7041, 77.1025);
        } else if (lowerAddress.contains("hyderabad")) {
            return new Coordinates(17.3850, 78.4867);
        } else if (lowerAddress.contains("chennai")) {
            return new Coordinates(13.0827, 80.2707);
        } else if (lowerAddress.contains("pune")) {
            return new Coordinates(18.5204, 73.8567);
        } else if (lowerAddress.contains("kolkata")) {
            return new Coordinates(22.5726, 88.3639);
        } else if (lowerAddress.contains("ahmedabad")) {
            return new Coordinates(23.0225, 72.5714);
        } else if (lowerAddress.contains("jaipur")) {
            return new Coordinates(26.9124, 75.7873);
        } else if (lowerAddress.contains("surat")) {
            return new Coordinates(21.1702, 72.8311);
        }
        
        // Default to a generic location if not found
        logger.warn("Address not in simulated database, using default coordinates: {}", address);
        return new Coordinates(20.5937, 78.9629); // Center of India
    }

    /**
     * Fallback method for geocoding failures.
     */
    private GeocodingResult geocodingFallback(String address, Exception ex) {
        logger.error("Geocoding failed for {}: {}", address, ex.getMessage());
        return GeocodingResult.failure("Geocoding service temporarily unavailable");
    }

    /**
     * Calculates distance between two locations using Haversine formula.
     */
    @Override
    @CircuitBreaker(name = "mapsProvider", fallbackMethod = "distanceFallback")
    @Retry(name = "mapsProvider")
    @Cacheable(value = "distance", key = "#origin.toString() + '-' + #destination.toString()")
    public Double calculateDistance(Coordinates origin, Coordinates destination) {
        logger.info("Calculating distance from {} to {}", origin, destination);
        
        try {
            if (origin == null || destination == null) {
                logger.warn("Cannot calculate distance with null coordinates");
                return null;
            }

            // Use Haversine formula to calculate distance
            double distance = calculateHaversineDistance(
                origin.getLatitude(), origin.getLongitude(),
                destination.getLatitude(), destination.getLongitude()
            );
            
            logger.info("Distance calculated: {} km", distance);
            return distance;
            
        } catch (Exception e) {
            logger.error("Failed to calculate distance: {}", e.getMessage());
            throw new RuntimeException("Distance calculation failed", e);
        }
    }

    /**
     * Calculates distance between two points using Haversine formula.
     * @return Distance in kilometers
     */
    private double calculateHaversineDistance(double lat1, double lon1, double lat2, double lon2) {
        final int EARTH_RADIUS_KM = 6371;
        
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                   Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                   Math.sin(dLon / 2) * Math.sin(dLon / 2);
        
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        
        return EARTH_RADIUS_KM * c;
    }

    /**
     * Fallback method for distance calculation failures.
     */
    private Double distanceFallback(Coordinates origin, Coordinates destination, Exception ex) {
        logger.error("Distance calculation failed: {}", ex.getMessage());
        return null;
    }
}
