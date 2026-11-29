package com.jobportal.service;

import com.jobportal.model.Coordinates;
import com.jobportal.model.GeocodingResult;
import com.jobportal.model.Job;
import com.jobportal.model.JobLocation;
import com.jobportal.repository.JobLocationRepository;
import com.jobportal.repository.JobRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Implementation of maps service with caching and error handling.
 */
@Service
public class MapsServiceImpl implements MapsService {

    private static final Logger logger = LoggerFactory.getLogger(MapsServiceImpl.class);

    private final ApiGateway apiGateway;
    private final JobLocationRepository jobLocationRepository;
    private final JobRepository jobRepository;

    public MapsServiceImpl(ApiGateway apiGateway, 
                          JobLocationRepository jobLocationRepository,
                          JobRepository jobRepository) {
        this.apiGateway = apiGateway;
        this.jobLocationRepository = jobLocationRepository;
        this.jobRepository = jobRepository;
    }

    @Override
    @Transactional
    public JobLocation geocodeJobLocation(Job job) {
        if (job == null || job.getLocation() == null || job.getLocation().isEmpty()) {
            logger.warn("Cannot geocode job with null or empty location");
            return null;
        }

        // Check if already geocoded
        JobLocation existingLocation = jobLocationRepository.findByJob(job).orElse(null);
        if (existingLocation != null && existingLocation.getLatitude() != null) {
            logger.info("Job {} already geocoded", job.getId());
            return existingLocation;
        }

        logger.info("Geocoding job {} at location: {}", job.getId(), job.getLocation());

        // Call geocoding service
        GeocodingResult result = apiGateway.geocodeAddress(job.getLocation());

        JobLocation jobLocation;
        if (existingLocation != null) {
            jobLocation = existingLocation;
        } else {
            jobLocation = new JobLocation();
            jobLocation.setJob(job);
            jobLocation.setAddress(job.getLocation());
        }

        if (result.isSuccess() && result.getCoordinates() != null) {
            jobLocation.setLatitude(result.getCoordinates().getLatitude());
            jobLocation.setLongitude(result.getCoordinates().getLongitude());
            jobLocation.setGeocodedAt(LocalDateTime.now());
            jobLocation.setGeocodingFailed(false);
            logger.info("Successfully geocoded job {} to coordinates: {}, {}", 
                    job.getId(), jobLocation.getLatitude(), jobLocation.getLongitude());
        } else {
            jobLocation.setGeocodingFailed(true);
            jobLocation.setGeocodedAt(LocalDateTime.now());
            logger.warn("Failed to geocode job {}: {}", job.getId(), result.getErrorMessage());
        }

        return jobLocationRepository.save(jobLocation);
    }

    @Override
    public Double calculateDistanceToJob(Coordinates userCoordinates, Job job) {
        if (userCoordinates == null || job == null) {
            logger.warn("Cannot calculate distance with null parameters");
            return null;
        }

        // Get job location
        JobLocation jobLocation = jobLocationRepository.findByJob(job).orElse(null);
        
        if (jobLocation == null || jobLocation.getLatitude() == null || jobLocation.getLongitude() == null) {
            logger.warn("Job {} has no geocoded location", job.getId());
            return null;
        }

        if (jobLocation.isGeocodingFailed()) {
            logger.warn("Job {} geocoding previously failed", job.getId());
            return null;
        }

        Coordinates jobCoordinates = new Coordinates(
                jobLocation.getLatitude(),
                jobLocation.getLongitude()
        );

        // Calculate distance using API Gateway
        Double distance = apiGateway.calculateDistance(userCoordinates, jobCoordinates);
        
        if (distance != null) {
            logger.debug("Distance from user to job {}: {} km", job.getId(), distance);
        }
        
        return distance;
    }

    @Override
    public List<Job> filterJobsByDistance(List<Job> jobs, Coordinates userCoordinates, Double maxDistanceKm) {
        if (jobs == null || jobs.isEmpty()) {
            return jobs;
        }

        if (userCoordinates == null || maxDistanceKm == null || maxDistanceKm <= 0) {
            logger.warn("Invalid filter parameters, returning all jobs");
            return jobs;
        }

        logger.info("Filtering {} jobs by max distance {} km", jobs.size(), maxDistanceKm);

        List<Job> filteredJobs = jobs.stream()
                .filter(job -> {
                    Double distance = calculateDistanceToJob(userCoordinates, job);
                    return distance != null && distance <= maxDistanceKm;
                })
                .collect(Collectors.toList());

        logger.info("Filtered to {} jobs within {} km", filteredJobs.size(), maxDistanceKm);
        return filteredJobs;
    }

    @Override
    public String generateMapEmbedUrl(Job job) {
        if (job == null) {
            return null;
        }

        JobLocation jobLocation = jobLocationRepository.findByJob(job).orElse(null);
        
        if (jobLocation == null || jobLocation.getLatitude() == null || jobLocation.getLongitude() == null) {
            logger.warn("Cannot generate map URL for job {} without coordinates", job.getId());
            return null;
        }

        if (jobLocation.isGeocodingFailed()) {
            logger.warn("Cannot generate map URL for job {} with failed geocoding", job.getId());
            return null;
        }

        // Generate Google Maps embed URL
        // Format: https://www.google.com/maps/embed/v1/place?key=API_KEY&q=LAT,LNG
        String embedUrl = String.format(
                "https://www.google.com/maps/embed/v1/place?key=YOUR_API_KEY&q=%f,%f&zoom=15",
                jobLocation.getLatitude(),
                jobLocation.getLongitude()
        );

        logger.debug("Generated map embed URL for job {}", job.getId());
        return embedUrl;
    }

    /**
     * Scheduled task to geocode jobs without coordinates.
     * Runs every hour to process new jobs.
     */
    @Scheduled(fixedRate = 3600000) // 1 hour in milliseconds
    @Transactional
    public void geocodeJobsWithoutCoordinates() {
        logger.info("Starting scheduled geocoding task");
        
        // Find all active jobs
        List<Job> activeJobs = jobRepository.findByActiveTrue();
        
        int geocodedCount = 0;
        int failedCount = 0;
        
        for (Job job : activeJobs) {
            if (job.getLocation() == null || job.getLocation().isEmpty()) {
                continue;
            }
            
            // Check if already geocoded
            JobLocation existingLocation = jobLocationRepository.findByJob(job).orElse(null);
            
            // Skip if already geocoded successfully
            if (existingLocation != null && existingLocation.getLatitude() != null) {
                continue;
            }
            
            // Skip if geocoding failed recently (within last 24 hours)
            if (existingLocation != null && existingLocation.isGeocodingFailed() 
                    && existingLocation.getGeocodedAt() != null
                    && existingLocation.getGeocodedAt().isAfter(LocalDateTime.now().minusHours(24))) {
                continue;
            }
            
            // Attempt to geocode
            try {
                JobLocation result = geocodeJobLocation(job);
                if (result != null && result.getLatitude() != null) {
                    geocodedCount++;
                    logger.info("Successfully geocoded job {}: {}", job.getId(), job.getLocation());
                } else {
                    failedCount++;
                    logger.warn("Failed to geocode job {}: {}", job.getId(), job.getLocation());
                }
            } catch (Exception e) {
                failedCount++;
                logger.error("Error geocoding job {}: {}", job.getId(), e.getMessage());
            }
            
            // Rate limiting: small delay between geocoding requests
            try {
                Thread.sleep(100); // 100ms delay
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        
        logger.info("Geocoding task completed. Geocoded: {}, Failed: {}", geocodedCount, failedCount);
    }
}
