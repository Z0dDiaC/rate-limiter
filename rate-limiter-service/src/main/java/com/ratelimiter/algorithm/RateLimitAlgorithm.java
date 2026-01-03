package com.ratelimiter.algorithm;

import com.ratelimiter.model.RateLimitConfig;
import com.ratelimiter.model.RateLimitRecord;

/**
 * Interface for rate limiting algorithms
 * Algorithms are stateless - all state is stored in RateLimitRecord
 */
public interface RateLimitAlgorithm {
    
    /**
     * Check if a request is allowed based on the current rate limit record and configuration
     * 
     * @param record Current rate limit record (may be null for first request)
     * @param config Rate limit configuration
     * @return AlgorithmResult containing allowed status and updated state
     */
    AlgorithmResult checkLimit(RateLimitRecord record, RateLimitConfig config);
    
    /**
     * Get the algorithm type name
     */
    String getAlgorithmType();
}

