package com.jobportal.repository;

import com.jobportal.model.Job;
import com.jobportal.model.JobLocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for job location operations.
 */
@Repository
public interface JobLocationRepository extends JpaRepository<JobLocation, Long> {

    /**
     * Finds location by job.
     */
    Optional<JobLocation> findByJob(Job job);

    /**
     * Finds all jobs without geocoded coordinates.
     */
    List<JobLocation> findByLatitudeIsNullAndGeocodingFailedFalse();

    /**
     * Finds all jobs with valid coordinates.
     */
    List<JobLocation> findByLatitudeIsNotNullAndLongitudeIsNotNull();
}
