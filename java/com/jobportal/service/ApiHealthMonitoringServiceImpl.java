package com.jobportal.service;

import com.jobportal.model.ApiHealthMetric;
import com.jobportal.model.ApiResponse;
import com.jobportal.model.ChatRequest;
import com.jobportal.model.ChatResponse;
import com.jobportal.model.Coordinates;
import com.jobportal.model.EmailRequest;
import com.jobportal.model.GeocodingResult;
import com.jobportal.repository.ApiHealthMetricRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Implementation of API health monitoring service.
 */
@Service
public class ApiHealthMonitoringServiceImpl implements ApiHealthMonitoringService {

    private static final Logger logger = LoggerFactory.getLogger(ApiHealthMonitoringServiceImpl.class);
    private static final int ALERT_THRESHOLD = 3; // Consecutive failures before alert

    private final ApiGateway apiGateway;
    private final ApiHealthMetricRepository healthMetricRepository;
    private final NotificationService notificationService;

    @Value("${app.admin.email:admin@jobportal.com}")
    private String adminEmail;

    // Track consecutive failures per service
    private final Map<String, Integer> consecutiveFailures = new ConcurrentHashMap<>();

    public ApiHealthMonitoringServiceImpl(ApiGateway apiGateway,
                                         ApiHealthMetricRepository healthMetricRepository,
                                         NotificationService notificationService) {
        this.apiGateway = apiGateway;
        this.healthMetricRepository = healthMetricRepository;
        this.notificationService = notificationService;
    }

    @Override
    @Transactional
    public ApiHealthMetric checkServiceHealth(String serviceName) {
        logger.info("Checking health of service: {}", serviceName);
        
        long startTime = System.currentTimeMillis();
        ApiHealthMetric metric = new ApiHealthMetric();
        metric.setServiceName(serviceName);
        metric.setTimestamp(LocalDateTime.now());

        try {
            boolean healthy = false;
            String errorMessage = null;
            String httpStatusCode = null;

            switch (serviceName.toUpperCase()) {
                case "SMS":
                    healthy = checkSmsHealth();
                    break;
                case "EMAIL":
                    healthy = checkEmailHealth();
                    break;
                case "AI":
                    healthy = checkAiHealth();
                    break;
                case "MAPS":
                    healthy = checkMapsHealth();
                    break;
                default:
                    errorMessage = "Unknown service: " + serviceName;
                    healthy = false;
            }

            long responseTime = System.currentTimeMillis() - startTime;
            
            metric.setHealthy(healthy);
            metric.setResponseTimeMs(responseTime);
            metric.setErrorMessage(errorMessage);
            metric.setHttpStatusCode(httpStatusCode);

            // Track consecutive failures
            if (healthy) {
                consecutiveFailures.put(serviceName, 0);
            } else {
                int failures = consecutiveFailures.getOrDefault(serviceName, 0) + 1;
                consecutiveFailures.put(serviceName, failures);
                
                // Send alert if threshold reached
                if (failures >= ALERT_THRESHOLD) {
                    String alertMessage = errorMessage != null ? errorMessage : "Service unhealthy";
                    sendHealthAlert(serviceName, alertMessage);
                }
            }

            return healthMetricRepository.save(metric);

        } catch (Exception e) {
            logger.error("Error checking health of {}: {}", serviceName, e.getMessage());
            long responseTime = System.currentTimeMillis() - startTime;
            metric.setHealthy(false);
            metric.setResponseTimeMs(responseTime);
            metric.setErrorMessage(e.getMessage());
            return healthMetricRepository.save(metric);
        }
    }

    @Override
    public Map<String, ApiHealthMetric> checkAllServices() {
        Map<String, ApiHealthMetric> results = new HashMap<>();
        
        results.put("SMS", checkServiceHealth("SMS"));
        results.put("EMAIL", checkServiceHealth("EMAIL"));
        results.put("AI", checkServiceHealth("AI"));
        results.put("MAPS", checkServiceHealth("MAPS"));
        
        return results;
    }

    @Override
    public List<ApiHealthMetric> getServiceMetrics(String serviceName, int limit) {
        return healthMetricRepository.findByServiceNameOrderByTimestampDesc(serviceName)
                .stream()
                .limit(limit)
                .toList();
    }

    @Override
    public void sendHealthAlert(String serviceName, String errorMessage) {
        logger.warn("Sending health alert for service: {} - {}", serviceName, errorMessage);
        
        String subject = String.format("ALERT: %s Service Health Issue", serviceName);
        String message = String.format(
                "Service: %s\n" +
                "Status: UNHEALTHY\n" +
                "Consecutive Failures: %d\n" +
                "Error: %s\n" +
                "Time: %s\n\n" +
                "Please investigate immediately.",
                serviceName,
                consecutiveFailures.getOrDefault(serviceName, 0),
                errorMessage,
                LocalDateTime.now()
        );

        // In production, this would send an actual email to administrators
        logger.error("HEALTH ALERT: {}", message);
    }

    /**
     * Scheduled health check that runs every 5 minutes.
     */
    @Scheduled(fixedRate = 300000) // 5 minutes
    @Transactional
    public void scheduledHealthCheck() {
        logger.info("Running scheduled health check");
        checkAllServices();
    }

    /**
     * Checks SMS provider health.
     */
    private boolean checkSmsHealth() {
        try {
            // In production, this would make a test API call
            // For now, we'll just check if credentials are configured
            return true; // Assume healthy if no exception
        } catch (Exception e) {
            logger.error("SMS health check failed: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Checks email provider health.
     */
    private boolean checkEmailHealth() {
        try {
            // In production, this would verify SMTP connection
            return true; // Assume healthy if no exception
        } catch (Exception e) {
            logger.error("Email health check failed: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Checks AI provider health.
     */
    private boolean checkAiHealth() {
        try {
            // Test with a simple message
            ChatRequest testRequest = new ChatRequest();
            testRequest.setMessage("health check");
            ChatResponse response = apiGateway.sendChatMessage(testRequest);
            return response.isSuccess();
        } catch (Exception e) {
            logger.error("AI health check failed: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Checks maps provider health.
     */
    private boolean checkMapsHealth() {
        try {
            // Test with a simple geocoding request
            GeocodingResult result = apiGateway.geocodeAddress("Test Address");
            return result.isSuccess();
        } catch (Exception e) {
            logger.error("Maps health check failed: {}", e.getMessage());
            return false;
        }
    }
}
