package com.jobportal.repository;

import com.jobportal.model.ApiHealthMetric;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository for API health metric operations.
 */
@Repository
public interface ApiHealthMetricRepository extends JpaRepository<ApiHealthMetric, Long> {

    /**
     * Finds all metrics for a specific service.
     */
    List<ApiHealthMetric> findByServiceNameOrderByTimestampDesc(String serviceName);

    /**
     * Finds recent metrics for a service.
     */
    List<ApiHealthMetric> findByServiceNameAndTimestampAfterOrderByTimestampDesc(
            String serviceName, LocalDateTime since);

    /**
     * Finds the most recent metric for a service.
     */
    ApiHealthMetric findFirstByServiceNameOrderByTimestampDesc(String serviceName);

    /**
     * Deletes old metrics (cleanup task).
     */
    void deleteByTimestampBefore(LocalDateTime cutoffTime);
}
