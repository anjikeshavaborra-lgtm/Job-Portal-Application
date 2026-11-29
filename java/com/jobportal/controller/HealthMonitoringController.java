package com.jobportal.controller;

import com.jobportal.model.ApiHealthMetric;
import com.jobportal.service.ApiHealthMonitoringService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST controller for API health monitoring endpoints.
 * Restricted to ADMIN role only.
 */
@RestController
@RequestMapping("/api/health")
@PreAuthorize("hasRole('ADMIN')")
public class HealthMonitoringController {

    private final ApiHealthMonitoringService healthMonitoringService;

    public HealthMonitoringController(ApiHealthMonitoringService healthMonitoringService) {
        this.healthMonitoringService = healthMonitoringService;
    }

    /**
     * Gets health status of all external services.
     */
    @GetMapping("/services")
    public ResponseEntity<Map<String, ApiHealthMetric>> getAllServicesHealth() {
        Map<String, ApiHealthMetric> health = healthMonitoringService.checkAllServices();
        return ResponseEntity.ok(health);
    }

    /**
     * Gets health status of a specific service.
     */
    @GetMapping("/services/{serviceName}")
    public ResponseEntity<ApiHealthMetric> getServiceHealth(@PathVariable String serviceName) {
        ApiHealthMetric health = healthMonitoringService.checkServiceHealth(serviceName);
        return ResponseEntity.ok(health);
    }

    /**
     * Gets recent health metrics for a service.
     */
    @GetMapping("/metrics/{serviceName}")
    public ResponseEntity<List<ApiHealthMetric>> getServiceMetrics(
            @PathVariable String serviceName,
            @RequestParam(defaultValue = "10") int limit) {
        List<ApiHealthMetric> metrics = healthMonitoringService.getServiceMetrics(serviceName, limit);
        return ResponseEntity.ok(metrics);
    }
}
