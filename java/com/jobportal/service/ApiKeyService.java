package com.jobportal.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Service for secure API key management with AES-256 encryption.
 * API keys are retrieved from environment variables and can be encrypted for storage.
 */
@Service
public class ApiKeyService {

    private static final Logger logger = LoggerFactory.getLogger(ApiKeyService.class);
    private static final String ALGORITHM = "AES";
    private static final String REDACTED = "[REDACTED]";

    @Value("${TWILIO_ACCOUNT_SID:}")
    private String twilioAccountSid;

    @Value("${TWILIO_AUTH_TOKEN:}")
    private String twilioAuthToken;

    @Value("${OPENAI_API_KEY:}")
    private String openaiApiKey;

    @Value("${GOOGLE_MAPS_API_KEY:}")
    private String googleMapsApiKey;

    // Encryption key - in production, this should be stored securely (e.g., AWS KMS, HashiCorp Vault)
    private static final String ENCRYPTION_KEY_BASE64 = "dGhpc2lzYXNlY3JldGtleWZvcmVuY3J5cHRpb24="; // Example key

    /**
     * Retrieves Twilio Account SID from environment.
     */
    public String getTwilioAccountSid() {
        return twilioAccountSid;
    }

    /**
     * Retrieves Twilio Auth Token from environment.
     */
    public String getTwilioAuthToken() {
        return twilioAuthToken;
    }

    /**
     * Retrieves OpenAI API key from environment.
     */
    public String getOpenaiApiKey() {
        return openaiApiKey;
    }

    /**
     * Retrieves Google Maps API key from environment.
     */
    public String getGoogleMapsApiKey() {
        return googleMapsApiKey;
    }

    /**
     * Encrypts an API key using AES-256 encryption.
     * @param plainTextKey The plain text API key
     * @return Base64-encoded encrypted key
     */
    public String encryptApiKey(String plainTextKey) {
        try {
            SecretKey secretKey = getSecretKey();
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);
            byte[] encryptedBytes = cipher.doFinal(plainTextKey.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(encryptedBytes);
        } catch (Exception e) {
            logger.error("Failed to encrypt API key", e);
            throw new RuntimeException("Encryption failed", e);
        }
    }

    /**
     * Decrypts an encrypted API key.
     * @param encryptedKey Base64-encoded encrypted key
     * @return Plain text API key
     */
    public String decryptApiKey(String encryptedKey) {
        try {
            SecretKey secretKey = getSecretKey();
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, secretKey);
            byte[] decodedBytes = Base64.getDecoder().decode(encryptedKey);
            byte[] decryptedBytes = cipher.doFinal(decodedBytes);
            return new String(decryptedBytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            logger.error("Failed to decrypt API key", e);
            throw new RuntimeException("Decryption failed", e);
        }
    }

    /**
     * Redacts an API key for safe logging.
     * Shows only first 4 and last 4 characters.
     * @param apiKey The API key to redact
     * @return Redacted API key
     */
    public String redactApiKey(String apiKey) {
        if (apiKey == null || apiKey.isEmpty()) {
            return REDACTED;
        }
        if (apiKey.length() <= 8) {
            return REDACTED;
        }
        return apiKey.substring(0, 4) + "****" + apiKey.substring(apiKey.length() - 4);
    }

    /**
     * Checks if a string contains any known API key.
     * Used to prevent API key leakage in logs and error messages.
     * @param text The text to check
     * @return true if text contains an API key
     */
    public boolean containsApiKey(String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        return (twilioAccountSid != null && !twilioAccountSid.isEmpty() && text.contains(twilioAccountSid))
                || (twilioAuthToken != null && !twilioAuthToken.isEmpty() && text.contains(twilioAuthToken))
                || (openaiApiKey != null && !openaiApiKey.isEmpty() && text.contains(openaiApiKey))
                || (googleMapsApiKey != null && !googleMapsApiKey.isEmpty() && text.contains(googleMapsApiKey));
    }

    /**
     * Sanitizes text by redacting any API keys found.
     * @param text The text to sanitize
     * @return Sanitized text with API keys redacted
     */
    public String sanitizeText(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        String sanitized = text;
        if (twilioAccountSid != null && !twilioAccountSid.isEmpty()) {
            sanitized = sanitized.replace(twilioAccountSid, REDACTED);
        }
        if (twilioAuthToken != null && !twilioAuthToken.isEmpty()) {
            sanitized = sanitized.replace(twilioAuthToken, REDACTED);
        }
        if (openaiApiKey != null && !openaiApiKey.isEmpty()) {
            sanitized = sanitized.replace(openaiApiKey, REDACTED);
        }
        if (googleMapsApiKey != null && !googleMapsApiKey.isEmpty()) {
            sanitized = sanitized.replace(googleMapsApiKey, REDACTED);
        }
        return sanitized;
    }

    /**
     * Retrieves the secret key for encryption/decryption.
     * In production, this should be retrieved from a secure key management service.
     */
    private SecretKey getSecretKey() {
        byte[] decodedKey = Base64.getDecoder().decode(ENCRYPTION_KEY_BASE64);
        return new SecretKeySpec(decodedKey, 0, decodedKey.length, ALGORITHM);
    }

    /**
     * Generates a new random encryption key (for key rotation).
     * @return Base64-encoded encryption key
     */
    public String generateNewEncryptionKey() {
        try {
            KeyGenerator keyGenerator = KeyGenerator.getInstance(ALGORITHM);
            keyGenerator.init(256, new SecureRandom());
            SecretKey secretKey = keyGenerator.generateKey();
            return Base64.getEncoder().encodeToString(secretKey.getEncoded());
        } catch (Exception e) {
            logger.error("Failed to generate encryption key", e);
            throw new RuntimeException("Key generation failed", e);
        }
    }
}
