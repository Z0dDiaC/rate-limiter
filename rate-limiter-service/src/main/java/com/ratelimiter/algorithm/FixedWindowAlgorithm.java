package com.ratelimiter.algorithm;

import com.ratelimiter.model.RateLimitConfig;
import com.ratelimiter.model.RateLimitRecord;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Fixed Window Algorithm Implementation
 * 
 * Divides time into fixed windows (e.g., per minute).
 * Counts requests in the current window.
 * Resets count at window boundary.
 */
@Slf4j
@Component
public class FixedWindowAlgorithm implements RateLimitAlgorithm {
    
    private static final String ALGORITHM_TYPE = "FIXED_WINDOW";
    
    @Override
    public AlgorithmResult checkLimit(RateLimitRecord record, RateLimitConfig config) {
        int maxRequests = config.getMaxRequests();
        int windowSeconds = config.getTimeWindowSeconds();
        
        Instant now = Instant.now();
        LocalDateTime nowLocal = LocalDateTime.ofInstant(now, ZoneId.systemDefault());
        
        // Initialize or get current state
        int currentCount;
        LocalDateTime windowStart;
        
        if (record == null || record.getWindowStart() == null) {
            // First request - start new window
            currentCount = 0;
            windowStart = nowLocal;
        } else {
            windowStart = record.getWindowStart();
            currentCount = record.getCurrentCount() != null ? record.getCurrentCount() : 0;
            
            // Check if we're in a new window
            long secondsSinceWindowStart = java.time.Duration.between(windowStart, nowLocal).getSeconds();
            if (secondsSinceWindowStart >= windowSeconds) {
                // New window - reset
                currentCount = 0;
                windowStart = nowLocal;
            }
        }
        
        // Check if request is allowed
        boolean allowed = currentCount < maxRequests;
        
        if (allowed) {
            currentCount++;
        }
        
        // Calculate remaining requests
        int remainingRequests = Math.max(0, maxRequests - currentCount);
        
        // Calculate reset time (end of current window)
        LocalDateTime windowEnd = windowStart.plusSeconds(windowSeconds);
        Instant resetTime = windowEnd.atZone(ZoneId.systemDefault()).toInstant();
        
        log.debug("Fixed window check - allowed: {}, count: {}/{}, remaining: {}", 
                allowed, currentCount, maxRequests, remainingRequests);
        
        return AlgorithmResult.builder()
                .allowed(allowed)
                .remainingRequests(remainingRequests)
                .resetTime(resetTime)
                .currentCount(currentCount)
                .windowStart(windowStart.atZone(ZoneId.systemDefault()).toInstant())
                .build();
    }
    
    @Override
    public String getAlgorithmType() {
        return ALGORITHM_TYPE;
    }
}

