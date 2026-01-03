package com.ratelimiter.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RateLimitResponse {
    private boolean allowed;
    private int remainingRequests;
    private Instant resetTime;
    private String message; // Optional message for rate limit exceeded
}

