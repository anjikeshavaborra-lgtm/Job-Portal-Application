package com.jobportal.repository;

import com.jobportal.model.AppUser;
import com.jobportal.model.ExperienceLevel;
import com.jobportal.model.Job;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface JobRepository extends JpaRepository<Job, Long> {
    List<Job> findByEmployer(AppUser employer);
    long countByEmployer(AppUser employer);
    List<Job> findByActiveTrue();

    // Keyword search (title or description, case-insensitive)
    @Query("SELECT j FROM Job j WHERE j.active = true AND (LOWER(j.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(j.description) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    List<Job> findByKeyword(@Param("keyword") String keyword);

    // Single filters
    List<Job> findByActiveTrueAndCategoryIgnoreCase(String category);
    List<Job> findByActiveTrueAndLocationContainingIgnoreCase(String location);
    List<Job> findByActiveTrueAndExperienceLevel(ExperienceLevel experienceLevel);

    // Combined search with all filters (nulls ignored)
    @Query("SELECT j FROM Job j WHERE j.active = true " +
           "AND (:keyword IS NULL OR LOWER(j.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(j.description) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
           "AND (:category IS NULL OR LOWER(j.category) = LOWER(:category)) " +
           "AND (:location IS NULL OR LOWER(j.location) LIKE LOWER(CONCAT('%', :location, '%'))) " +
           "AND (:experienceLevel IS NULL OR j.experienceLevel = :experienceLevel)")
    List<Job> searchJobs(@Param("keyword") String keyword,
                         @Param("category") String category,
                         @Param("location") String location,
                         @Param("experienceLevel") ExperienceLevel experienceLevel);
}
