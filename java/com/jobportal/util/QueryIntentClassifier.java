package com.jobportal.util;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Utility for classifying user query intent for chatbot routing.
 */
@Component
public class QueryIntentClassifier {

    // Intent categories
    public static final String APPLICATION_STATUS = "APPLICATION_STATUS";
    public static final String JOB_RECOMMENDATIONS = "JOB_RECOMMENDATIONS";
    public static final String PROFILE_COMPLETION = "PROFILE_COMPLETION";
    public static final String NAVIGATION_HELP = "NAVIGATION_HELP";
    public static final String EMPLOYER_APPLICANTS = "EMPLOYER_APPLICANTS";
    public static final String GENERAL = "GENERAL";

    // Keyword patterns for each intent
    private static final Map<String, Pattern> INTENT_PATTERNS = new HashMap<>();

    static {
        // Application status keywords
        INTENT_PATTERNS.put(APPLICATION_STATUS, Pattern.compile(
                "\\b(application|status|applied|submission|where is my|track|check)\\b",
                Pattern.CASE_INSENSITIVE
        ));

        // Job recommendation keywords
        INTENT_PATTERNS.put(JOB_RECOMMENDATIONS, Pattern.compile(
                "\\b(job|recommend|suitable|position|opening|vacancy|find|search|match|opportunity)\\b",
                Pattern.CASE_INSENSITIVE
        ));

        // Profile completion keywords
        INTENT_PATTERNS.put(PROFILE_COMPLETION, Pattern.compile(
                "\\b(profile|complete|update|resume|cv|skill|experience|missing|fill)\\b",
                Pattern.CASE_INSENSITIVE
        ));

        // Navigation help keywords
        INTENT_PATTERNS.put(NAVIGATION_HELP, Pattern.compile(
                "\\b(how|where|what|apply|submit|upload|navigate|find|go to|access)\\b",
                Pattern.CASE_INSENSITIVE
        ));

        // Employer applicants keywords
        INTENT_PATTERNS.put(EMPLOYER_APPLICANTS, Pattern.compile(
                "\\b(applicant|candidate|application|received|posted|my job|hiring)\\b",
                Pattern.CASE_INSENSITIVE
        ));
    }

    /**
     * Classifies user query into an intent category.
     * 
     * @param query User's query text
     * @return Intent category
     */
    public String classify(String query) {
        if (query == null || query.trim().isEmpty()) {
            return GENERAL;
        }

        String normalizedQuery = query.toLowerCase().trim();

        // Check each intent pattern
        for (Map.Entry<String, Pattern> entry : INTENT_PATTERNS.entrySet()) {
            if (entry.getValue().matcher(normalizedQuery).find()) {
                return entry.getKey();
            }
        }

        // Default to general if no specific intent detected
        return GENERAL;
    }

    /**
     * Classifies query and returns confidence score.
     * 
     * @param query User's query text
     * @return Map of intent to confidence score (0.0 to 1.0)
     */
    public Map<String, Double> classifyWithConfidence(String query) {
        Map<String, Double> scores = new HashMap<>();

        if (query == null || query.trim().isEmpty()) {
            scores.put(GENERAL, 1.0);
            return scores;
        }

        String normalizedQuery = query.toLowerCase().trim();
        int totalMatches = 0;

        // Count matches for each intent
        Map<String, Integer> matchCounts = new HashMap<>();
        for (Map.Entry<String, Pattern> entry : INTENT_PATTERNS.entrySet()) {
            int matches = countMatches(entry.getValue(), normalizedQuery);
            if (matches > 0) {
                matchCounts.put(entry.getKey(), matches);
                totalMatches += matches;
            }
        }

        // Calculate confidence scores
        if (totalMatches > 0) {
            for (Map.Entry<String, Integer> entry : matchCounts.entrySet()) {
                double confidence = (double) entry.getValue() / totalMatches;
                scores.put(entry.getKey(), confidence);
            }
        } else {
            scores.put(GENERAL, 1.0);
        }

        return scores;
    }

    /**
     * Counts the number of pattern matches in the text.
     */
    private int countMatches(Pattern pattern, String text) {
        int count = 0;
        java.util.regex.Matcher matcher = pattern.matcher(text);
        while (matcher.find()) {
            count++;
        }
        return count;
    }

    /**
     * Gets a human-readable description of the intent.
     */
    public String getIntentDescription(String intent) {
        switch (intent) {
            case APPLICATION_STATUS:
                return "Checking application status";
            case JOB_RECOMMENDATIONS:
                return "Looking for job recommendations";
            case PROFILE_COMPLETION:
                return "Profile completion assistance";
            case NAVIGATION_HELP:
                return "Navigation and how-to help";
            case EMPLOYER_APPLICANTS:
                return "Employer applicant management";
            case GENERAL:
            default:
                return "General inquiry";
        }
    }
}
