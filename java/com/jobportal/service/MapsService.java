package com.jobportal.service;

import com.jobportal.model.Coordinates;
import com.jobportal.model.Job;
import com.jobportal.model.JobLocation;

import java.util.List;

/**
 * Service for maps integration and location-based features.
 */
public interface MapsService {

    /**
     * Geocodes a job's location and stores the coordinates.
     * @param job The job to geocode
     * @return JobLocation with coordinates, or null if geocoding failed
     */
    JobLocation geocodeJobLocation(Job job);

    /**
     * Calculates distance from user location to a job.
     * @param userCoordinates User's location coordinates
     * @param job The job to calculate distance to
     * @return Distance in kilometers, or null if calculation failed
     */
    Double calculateDistanceToJob(Coordinates userCoordinates, Job job);

    /**
     * Filters jobs by maximum distance from user location.
     * @param jobs List of jobs to filter
     * @param userCoordinates User's location coordinates
     * @param maxDistanceKm Maximum distance in kilometers
     * @return Filtered list of jobs within distance
     */
    List<Job> filterJobsByDistance(List<Job> jobs, Coordinates userCoordinates, Double maxDistanceKm);

    /**
     * Generates a Google Maps embed URL for a job location.
     * @param job The job to generate map URL for
     * @return Google Maps embed URL, or null if job has no location
     */
    String generateMapEmbedUrl(Job job);
}
