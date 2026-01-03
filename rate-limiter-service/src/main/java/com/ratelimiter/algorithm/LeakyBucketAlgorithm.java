package com.ratelimiter.algorithm;

import com.ratelimiter.model.RateLimitConfig;
import com.ratelimiter.model.RateLimitRecord;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Leaky Bucket Algorithm Implementation
 * 
 * Maintains a bucket with fixed capacity.
 * Requests are added to the bucket.
 * Requests leak out at a constant rate.
 * Rejects requests when bucket is full.
 */
@Slf4j
@Component
public class LeakyBucketAlgorithm implements RateLimitAlgorithm {
    
    private static final String ALGORITHM_TYPE = "LEAKY_BUCKET";
    
    @Override
    public AlgorithmResult checkLimit(RateLimitRecord record, RateLimitConfig config) {
        if (config.getRefillRate() == null) {
            throw new IllegalArgumentException(
                    "Leaky bucket algorithm requires refillRate to be set"
            );
        }
        
        double capacity = config.getMaxRequests().doubleValue();
        double leakRate = config.getRefillRate(); // requests per second that leak out
        
        // Initialize or get current state
        double currentLevel; // Current level in the bucket
        LocalDateTime lastLeak;
        Instant now = Instant.now();
        
        if (record == null || record.getTokens() == null || record.getLastRefill() == null) {
            // First request - empty bucket
            currentLevel = 0.0;
            lastLeak = LocalDateTime.ofInstant(now, ZoneId.systemDefault());
        } else {
            currentLevel = record.getTokens();
            lastLeak = record.getLastRefill();
        }
        
        // Calculate time elapsed since last leak
        LocalDateTime nowLocal = LocalDateTime.ofInstant(now, ZoneId.systemDefault());
        long secondsElapsed = java.time.Duration.between(lastLeak, nowLocal).getSeconds();
        
        // Leak requests from bucket based on elapsed time
        if (secondsElapsed > 0) {
            double leaked = leakRate * secondsElapsed;
            currentLevel = Math.max(0.0, currentLevel - leaked);
            lastLeak = nowLocal;
        }
        
        // Check if request is allowed (bucket has space)
        boolean allowed = currentLevel < capacity;
        
        if (allowed) {
            // Add request to bucket
            currentLevel += 1.0;
        }
        
        // Calculate remaining capacity
        int remainingRequests = (int) Math.floor(capacity - currentLevel);
        
        // Calculate reset time (when bucket will be empty)
        if (currentLevel > 0 && leakRate > 0) {
            long secondsUntilEmpty = (long) Math.ceil(currentLevel / leakRate);
            Instant resetTime = now.plusSeconds(secondsUntilEmpty);
            
            log.debug("Leaky bucket check - allowed: {}, level: {}/{}, remaining: {}", 
                    allowed, currentLevel, capacity, remainingRequests);
            
            return AlgorithmResult.builder()
                    .allowed(allowed)
                    .remainingRequests(remainingRequests)
                    .resetTime(resetTime)
                    .tokens(currentLevel)
                    .lastRefill(lastLeak.atZone(ZoneId.systemDefault()).toInstant())
                    .build();
        } else {
            // Bucket is empty or no leak rate
            log.debug("Leaky bucket check - allowed: {}, level: {}/{}, remaining: {}", 
                    allowed, currentLevel, capacity, remainingRequests);
            
            return AlgorithmResult.builder()
                    .allowed(allowed)
                    .remainingRequests(remainingRequests)
                    .resetTime(now.plusSeconds(1)) // Default reset time
                    .tokens(currentLevel)
                    .lastRefill(lastLeak.atZone(ZoneId.systemDefault()).toInstant())
                    .build();
        }
    }
    
    @Override
    public String getAlgorithmType() {
        return ALGORITHM_TYPE;
    }
}

