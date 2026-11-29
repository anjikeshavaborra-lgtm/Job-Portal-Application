package com.jobportal.service;

import com.jobportal.model.AppUser;
import com.jobportal.model.Coordinates;
import com.jobportal.model.Job;
import com.jobportal.model.StudentProfile;
import com.jobportal.repository.JobRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Service for generating job recommendations based on profile and location.
 */
@Service
public class JobRecommendationService {

    private static final Logger logger = LoggerFactory.getLogger(JobRecommendationService.class);
    private static final double NEARBY_DISTANCE_KM = 10.0;
    private static final double DISTANCE_WEIGHT = 0.3;
    private static final double RELEVANCE_WEIGHT = 0.7;

    private final JobRepository jobRepository;
    private final MapsService mapsService;

    public JobRecommendationService(JobRepository jobRepository, MapsService mapsService) {
        this.jobRepository = jobRepository;
        this.mapsService = mapsService;
    }

    /**
     * Gets job recommendations for a user based on profile and location.
     * @param user The user to get recommendations for
     * @return List of recommended jobs sorted by combined score
     */
    public List<Job> getRecommendations(AppUser user) {
        if (user == null || user.getProfile() == null) {
            logger.warn("Cannot generate recommendations for user without profile");
            return List.of();
        }

        StudentProfile profile = user.getProfile();
        List<Job> allJobs = jobRepository.findByActiveTrue();

        if (allJobs.isEmpty()) {
            return List.of();
        }

        // Get user coordinates if available
        Coordinates userCoordinates = null;
        if (profile.getLocationLatitude() != null && profile.getLocationLongitude() != null) {
            userCoordinates = new Coordinates(
                    profile.getLocationLatitude(),
                    profile.getLocationLongitude()
            );
        }

        // Calculate scores for each job
        Map<Job, Double> jobScores = new HashMap<>();
        Coordinates finalUserCoordinates = userCoordinates;

        for (Job job : allJobs) {
            double relevanceScore = calculateRelevanceScore(job, profile);
            double distanceScore = calculateDistanceScore(job, finalUserCoordinates);
            
            // Combined score: weighted average of relevance and distance
            double combinedScore = (RELEVANCE_WEIGHT * relevanceScore) + (DISTANCE_WEIGHT * distanceScore);
            jobScores.put(job, combinedScore);
        }

        // Sort by combined score (descending)
        List<Job> recommendations = jobScores.entrySet().stream()
                .sorted(Map.Entry.<Job, Double>comparingByValue().reversed())
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());

        logger.info("Generated {} recommendations for user {}", recommendations.size(), user.getId());
        return recommendations;
    }

    /**
     * Calculates relevance score based on profile match.
     * @return Score between 0.0 and 1.0
     */
    private double calculateRelevanceScore(Job job, StudentProfile profile) {
        double score = 0.0;
        int factors = 0;

        // Match skills
        if (profile.getSkills() != null && !profile.getSkills().isEmpty() 
                && job.getRequiredSkills() != null && !job.getRequiredSkills().isEmpty()) {
            String[] profileSkills = profile.getSkills().toLowerCase().split(",");
            String jobSkills = job.getRequiredSkills().toLowerCase();
            
            int matchingSkills = 0;
            for (String skill : profileSkills) {
                if (jobSkills.contains(skill.trim())) {
                    matchingSkills++;
                }
            }
            
            if (profileSkills.length > 0) {
                score += (double) matchingSkills / profileSkills.length;
                factors++;
            }
        }

        // Base relevance if no specific matches
        if (factors == 0) {
            return 0.5; // Neutral score
        }

        return score / factors;
    }

    /**
     * Calculates distance score (higher score for closer jobs).
     * @return Score between 0.0 and 1.0
     */
    private double calculateDistanceScore(Job job, Coordinates userCoordinates) {
        if (userCoordinates == null) {
            return 0.5; // Neutral score if no location
        }

        Double distance = mapsService.calculateDistanceToJob(userCoordinates, job);
        
        if (distance == null) {
            return 0.5; // Neutral score if distance unknown
        }

        // Jobs within 10km get higher scores
        if (distance <= NEARBY_DISTANCE_KM) {
            return 1.0; // Maximum score for nearby jobs
        }

        // Gradually decrease score for farther jobs
        // Score = 1.0 - (distance - 10) / 100
        // At 110km, score = 0.0
        double score = 1.0 - ((distance - NEARBY_DISTANCE_KM) / 100.0);
        return Math.max(0.0, Math.min(1.0, score));
    }

    /**
     * Gets top N recommendations for a user.
     * @param user The user to get recommendations for
     * @param limit Maximum number of recommendations
     * @return List of top recommended jobs
     */
    public List<Job> getTopRecommendations(AppUser user, int limit) {
        List<Job> recommendations = getRecommendations(user);
        return recommendations.stream()
                .limit(limit)
                .collect(Collectors.toList());
    }
}
