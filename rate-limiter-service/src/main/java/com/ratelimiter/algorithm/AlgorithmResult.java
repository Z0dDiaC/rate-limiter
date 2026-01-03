package com.ratelimiter.algorithm;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Result of an algorithm check operation
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AlgorithmResult {
    private boolean allowed;
    private int remainingRequests;
    private Instant resetTime;
    private double tokens; // For token bucket
    private int currentCount; // For window-based algorithms
    private Instant windowStart; // For window-based algorithms
    private Instant lastRefill; // For token bucket
}

