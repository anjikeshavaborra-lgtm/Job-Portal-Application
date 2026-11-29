package com.jobportal.service;

import com.jobportal.model.ApiHealthMetric;

import java.util.List;
import java.util.Map;

/**
 * Service for monitoring health of external API services.
 */
public interface ApiHealthMonitoringService {

    /**
     * Checks health of a specific service.
     * @param serviceName Name of the service (SMS, EMAIL, AI, MAPS)
     * @return ApiHealthMetric with health status
     */
    ApiHealthMetric checkServiceHealth(String serviceName);

    /**
     * Checks health of all external services.
     * @return Map of service name to health metric
     */
    Map<String, ApiHealthMetric> checkAllServices();

    /**
     * Gets recent health metrics for a service.
     * @param serviceName Name of the service
     * @param limit Maximum number of metrics to return
     * @return List of recent health metrics
     */
    List<ApiHealthMetric> getServiceMetrics(String serviceName, int limit);

    /**
     * Sends health alert notification to administrators.
     * @param serviceName Name of the failing service
     * @param errorMessage Error details
     */
    void sendHealthAlert(String serviceName, String errorMessage);
}
