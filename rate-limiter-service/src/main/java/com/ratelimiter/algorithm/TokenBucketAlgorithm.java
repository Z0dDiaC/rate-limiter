package com.ratelimiter.algorithm;

import com.ratelimiter.model.RateLimitConfig;
import com.ratelimiter.model.RateLimitRecord;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Token Bucket Algorithm Implementation
 * 
 * Maintains a bucket with tokens that refill at a constant rate.
 * Allows burst traffic up to the bucket capacity.
 * Each request consumes one token.
 */
@Slf4j
@Component
public class TokenBucketAlgorithm implements RateLimitAlgorithm {
    
    private static final String ALGORITHM_TYPE = "TOKEN_BUCKET";
    
    @Override
    public AlgorithmResult checkLimit(RateLimitRecord record, RateLimitConfig config) {
        if (config.getBurstCapacity() == null || config.getRefillRate() == null) {
            throw new IllegalArgumentException(
                    "Token bucket algorithm requires burstCapacity and refillRate to be set"
            );
        }
        
        double capacity = config.getBurstCapacity().doubleValue();
        double refillRate = config.getRefillRate(); // tokens per second
        
        // Initialize or get current state
        double currentTokens;
        LocalDateTime lastRefill;
        Instant now = Instant.now();
        
        if (record == null || record.getTokens() == null || record.getLastRefill() == null) {
            // First request - initialize with full bucket
            currentTokens = capacity;
            lastRefill = LocalDateTime.ofInstant(now, ZoneId.systemDefault());
        } else {
            currentTokens = record.getTokens();
            lastRefill = record.getLastRefill();
        }
        
        // Calculate time elapsed since last refill
        LocalDateTime nowLocal = LocalDateTime.ofInstant(now, ZoneId.systemDefault());
        long secondsElapsed = java.time.Duration.between(lastRefill, nowLocal).getSeconds();
        
        // Refill tokens based on elapsed time
        if (secondsElapsed > 0) {
            double tokensToAdd = refillRate * secondsElapsed;
            currentTokens = Math.min(capacity, currentTokens + tokensToAdd);
            lastRefill = nowLocal;
        }
        
        // Check if request is allowed (has at least 1 token)
        boolean allowed = currentTokens >= 1.0;
        
        if (allowed) {
            // Consume one token
            currentTokens -= 1.0;
        }
        
        // Calculate remaining requests (floor of current tokens)
        int remainingRequests = (int) Math.floor(currentTokens);
        
        // Calculate reset time (when bucket will be full)
        double tokensNeeded = capacity - currentTokens;
        long secondsUntilFull = (long) Math.ceil(tokensNeeded / refillRate);
        Instant resetTime = now.plusSeconds(secondsUntilFull);
        
        log.debug("Token bucket check - allowed: {}, tokens: {}/{}, remaining: {}", 
                allowed, currentTokens, capacity, remainingRequests);
        
        return AlgorithmResult.builder()
                .allowed(allowed)
                .remainingRequests(remainingRequests)
                .resetTime(resetTime)
                .tokens(currentTokens)
                .lastRefill(lastRefill.atZone(ZoneId.systemDefault()).toInstant())
                .build();
    }
    
    @Override
    public String getAlgorithmType() {
        return ALGORITHM_TYPE;
    }
}

