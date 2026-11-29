package com.jobportal.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Optional;

/**
 * Web MVC configuration for registering interceptors.
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final Optional<RateLimitingInterceptor> rateLimitingInterceptor;

    public WebMvcConfig(Optional<RateLimitingInterceptor> rateLimitingInterceptor) {
        this.rateLimitingInterceptor = rateLimitingInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // Only add rate limiting interceptor if it's available (Redis is configured)
        rateLimitingInterceptor.ifPresent(interceptor ->
                registry.addInterceptor(interceptor).addPathPatterns("/api/**")
        );
    }
}
