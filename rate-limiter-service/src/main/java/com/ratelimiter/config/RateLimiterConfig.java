package com.ratelimiter.config;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

@Configuration
public class RateLimiterConfig {
    
    @Value("${ratelimiter.cache.config-ttl-seconds:300}")
    private long cacheTtlSeconds;
    
    @Value("${ratelimiter.default-algorithm:TOKEN_BUCKET}")
    private String defaultAlgorithm;
    
    /**
     * Caffeine cache for rate limit configurations
     * Caches client configurations to reduce database queries
     * TTL is configurable via application.yml
     */
    @Bean
    public Cache<String, com.ratelimiter.model.RateLimitConfig> rateLimitConfigCache() {
        return Caffeine.newBuilder()
                .expireAfterWrite(cacheTtlSeconds, TimeUnit.SECONDS)
                .maximumSize(10_000) // Maximum number of cached configurations
                .recordStats() // Enable cache statistics
                .build();
    }
    
    /**
     * Get the default algorithm type
     */
    public String getDefaultAlgorithm() {
        return defaultAlgorithm;
    }
}

