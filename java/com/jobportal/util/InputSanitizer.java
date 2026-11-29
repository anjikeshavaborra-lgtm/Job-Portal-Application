package com.jobportal.util;

import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/**
 * Utility for sanitizing user input to prevent injection attacks.
 */
@Component
public class InputSanitizer {

    // Patterns for detecting malicious content
    private static final Pattern SQL_INJECTION_PATTERN = Pattern.compile(
            "('.*(--|;|/\\*|\\*/|xp_|sp_|exec|execute|select|insert|update|delete|drop|create|alter|union).*')|" +
            "(\\b(select|insert|update|delete|drop|create|alter|union|exec|execute)\\b)",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern SCRIPT_TAG_PATTERN = Pattern.compile(
            "<script[^>]*>.*?</script>|<script[^>]*/>",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    private static final Pattern HTML_EVENT_PATTERN = Pattern.compile(
            "on\\w+\\s*=",
            Pattern.CASE_INSENSITIVE
    );

    /**
     * Sanitizes user input by removing or escaping dangerous patterns.
     * 
     * @param input User input to sanitize
     * @return Sanitized input
     */
    public String sanitize(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }

        String sanitized = input;

        // Remove script tags
        sanitized = SCRIPT_TAG_PATTERN.matcher(sanitized).replaceAll("");

        // Remove HTML event handlers
        sanitized = HTML_EVENT_PATTERN.matcher(sanitized).replaceAll("");

        // Escape HTML entities
        sanitized = escapeHtml(sanitized);

        // Note: SQL injection prevention is primarily handled by parameterized queries
        // This is just an additional layer of defense

        return sanitized.trim();
    }

    /**
     * Escapes HTML special characters.
     */
    private String escapeHtml(String input) {
        if (input == null) {
            return null;
        }

        return input
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#x27;")
                .replace("/", "&#x2F;");
    }

    /**
     * Checks if input contains SQL injection patterns.
     * This is for detection/logging purposes only.
     */
    public boolean containsSqlInjection(String input) {
        if (input == null || input.isEmpty()) {
            return false;
        }
        return SQL_INJECTION_PATTERN.matcher(input).find();
    }

    /**
     * Checks if input contains script tags.
     */
    public boolean containsScriptTags(String input) {
        if (input == null || input.isEmpty()) {
            return false;
        }
        return SCRIPT_TAG_PATTERN.matcher(input).find();
    }

    /**
     * Checks if input contains HTML event handlers.
     */
    public boolean containsHtmlEvents(String input) {
        if (input == null || input.isEmpty()) {
            return false;
        }
        return HTML_EVENT_PATTERN.matcher(input).find();
    }
}
