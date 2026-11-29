package com.jobportal.service;

import com.jobportal.model.ApiResponse;
import com.jobportal.model.ChatRequest;
import com.jobportal.model.ChatResponse;
import com.jobportal.model.Coordinates;
import com.jobportal.model.EmailRequest;
import com.jobportal.model.GeocodingResult;

/**
 * Unified interface for all third-party API communications with resilience patterns.
 * All methods are protected by circuit breakers, retry logic, and timeouts.
 */
public interface ApiGateway {

    /**
     * Sends SMS via configured SMS provider with retry and circuit breaker.
     * @param phoneNumber Recipient phone number
     * @param message SMS message content
     * @return ApiResponse with success status and provider response
     */
    ApiResponse sendSms(String phoneNumber, String message);

    /**
     * Sends email via Spring Mail with retry and circuit breaker.
     * @param emailRequest Email details including recipient, subject, body
     * @return ApiResponse with success status
     */
    ApiResponse sendEmail(EmailRequest emailRequest);

    /**
     * Sends message to AI provider for chatbot response.
     * @param chatRequest User message and conversation context
     * @return ChatResponse with AI-generated reply
     */
    ChatResponse sendChatMessage(ChatRequest chatRequest);

    /**
     * Geocodes address to coordinates using maps provider.
     * @param address Physical address to geocode
     * @return GeocodingResult with latitude and longitude
     */
    GeocodingResult geocodeAddress(String address);

    /**
     * Calculates distance between two locations.
     * @param origin Starting location coordinates
     * @param destination Ending location coordinates
     * @return Distance in kilometers
     */
    Double calculateDistance(Coordinates origin, Coordinates destination);
}
