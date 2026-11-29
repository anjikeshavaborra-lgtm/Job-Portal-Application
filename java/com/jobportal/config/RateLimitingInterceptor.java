package com.jobportal.config;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.ConsumptionProbe;
import io.github.bucket4j.distributed.proxy.ProxyManager;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.Duration;
import java.util.function.Supplier;

/**
 * Interceptor for enforcing rate limits on API endpoints using Bucket4j.
 * Uses token bucket algorithm with distributed state in Redis.
 * Only enabled when ProxyManager bean is available (Redis is configured).
 */
@Component
@ConditionalOnBean(ProxyManager.class)
public class RateLimitingInterceptor implements HandlerInterceptor {

    private final ProxyManager<String> proxyManager;

    public RateLimitingInterceptor(ProxyManager<String> proxyManager) {
        this.proxyManager = proxyManager;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String userId = extractUserId(request);
        String endpoint = request.getRequestURI();

        // Determine rate limit configuration based on endpoint
        Supplier<BucketConfiguration> configSupplier = getRateLimitConfig(endpoint);
        
        if (configSupplier == null) {
            // No rate limiting for this endpoint
            return true;
        }

        // Get or create bucket for this user and endpoint
        String bucketKey = userId + ":" + endpoint;
        Bucket bucket = proxyManager.builder().build(bucketKey, configSupplier);

        // Try to consume 1 token
        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);

        if (probe.isConsumed()) {
            // Request allowed
            response.addHeader("X-Rate-Limit-Remaining", String.valueOf(probe.getRemainingTokens()));
            return true;
        } else {
            // Rate limit exceeded
            long waitForRefill = probe.getNanosToWaitForRefill() / 1_000_000_000;
            response.addHeader("X-Rate-Limit-Retry-After-Seconds", String.valueOf(waitForRefill));
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.getWriter().write("{\"error\": \"Rate limit exceeded. Please try again later.\"}");
            response.setContentType("application/json");
            return false;
        }
    }

    /**
     * Extracts user ID from the request.
     * Uses authenticated user ID if available, otherwise uses IP address.
     */
    private String extractUserId(HttpServletRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated() && !"anonymousUser".equals(authentication.getPrincipal())) {
            return authentication.getName();
        }
        // Fallback to IP address for unauthenticated requests
        return request.getRemoteAddr();
    }

    /**
     * Returns rate limit configuration based on endpoint.
     */
    private Supplier<BucketConfiguration> getRateLimitConfig(String endpoint) {
        if (endpoint.contains("/api/otp/")) {
            // OTP endpoints: 5 requests per hour
            return () -> BucketConfiguration.builder()
                    .addLimit(Bandwidth.simple(5, Duration.ofHours(1)))
                    .build();
        } else if (endpoint.contains("/api/chatbot/")) {
            // Chatbot endpoints: 100 requests per hour
            return () -> BucketConfiguration.builder()
                    .addLimit(Bandwidth.simple(100, Duration.ofHours(1)))
                    .build();
        } else if (endpoint.contains("/api/maps/")) {
            // Maps endpoints: 50 requests per hour
            return () -> BucketConfiguration.builder()
                    .addLimit(Bandwidth.simple(50, Duration.ofHours(1)))
                    .build();
        }
        // No rate limiting for other endpoints
        return null;
    }
}
