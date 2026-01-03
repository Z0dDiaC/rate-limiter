package com.ratelimiter.algorithm;

import com.ratelimiter.model.RateLimitConfig;
import com.ratelimiter.model.RateLimitRecord;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Sliding Window Algorithm Implementation
 * 
 * Uses a time-based sliding window to track requests.
 * More accurate than fixed window but requires more state management.
 * For simplicity, this implementation uses a simplified sliding window
 * that tracks the current count and window start time.
 */
@Slf4j
@Component
public class SlidingWindowAlgorithm implements RateLimitAlgorithm {
    
    private static final String ALGORITHM_TYPE = "SLIDING_WINDOW";
    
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
            
            // Slide the window - remove requests outside the current window
            long secondsSinceWindowStart = java.time.Duration.between(windowStart, nowLocal).getSeconds();
            if (secondsSinceWindowStart >= windowSeconds) {
                // Window has slid - reset
                currentCount = 0;
                windowStart = nowLocal.minusSeconds(windowSeconds - 1); // Start window 1 second before now
            }
        }
        
        // Check if request is allowed
        boolean allowed = currentCount < maxRequests;
        
        if (allowed) {
            currentCount++;
        }
        
        // Calculate remaining requests
        int remainingRequests = Math.max(0, maxRequests - currentCount);
        
        // Calculate reset time (when oldest request in window expires)
        LocalDateTime windowEnd = windowStart.plusSeconds(windowSeconds);
        Instant resetTime = windowEnd.atZone(ZoneId.systemDefault()).toInstant();
        
        log.debug("Sliding window check - allowed: {}, count: {}/{}, remaining: {}", 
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

