package com.ratelimiter.service;

import com.ratelimiter.algorithm.AlgorithmResult;
import com.ratelimiter.model.RateLimitConfig;
import com.ratelimiter.model.RateLimitRequest;
import com.ratelimiter.model.RateLimitResponse;
import com.ratelimiter.util.RateLimitKeyGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class RateLimiterService {
    
    private final RateLimitConfigService configService;
    private final RateLimitChecker rateLimitChecker;
    private final RateLimitKeyGenerator keyGenerator;
    
    /**
     * Check if a request is allowed based on rate limiting rules
     * 
     * @param request The rate limit check request
     * @return RateLimitResponse with allowed status and remaining requests
     */
    public RateLimitResponse checkRateLimit(RateLimitRequest request) {
        log.debug("Checking rate limit for client: {}, identifier: {}", 
                request.getClientId(), request.getIdentifier());
        
        try {
            // Get configuration for client
            RateLimitConfig config = configService.getConfig(request.getClientId());
            
            // Override algorithm if specified in request
            if (request.getAlgorithm() != null && !request.getAlgorithm().isBlank()) {
                config = RateLimitConfig.builder()
                        .clientId(config.getClientId())
                        .algorithmType(request.getAlgorithm())
                        .maxRequests(config.getMaxRequests())
                        .timeWindowSeconds(config.getTimeWindowSeconds())
                        .burstCapacity(config.getBurstCapacity())
                        .refillRate(config.getRefillRate())
                        .build();
            }
            
            // Generate rate limit key
            String key = keyGenerator.generateKey(request.getClientId(), request.getIdentifier());
            
            // Check rate limit
            AlgorithmResult result = rateLimitChecker.checkLimit(key, request.getClientId(), config);
            
            // Build response
            RateLimitResponse response = RateLimitResponse.builder()
                    .allowed(result.isAllowed())
                    .remainingRequests(result.getRemainingRequests())
                    .resetTime(result.getResetTime())
                    .build();
            
            if (!result.isAllowed()) {
                response.setMessage("Rate limit exceeded. Try again after " + result.getResetTime());
            }
            
            log.debug("Rate limit check result - allowed: {}, remaining: {}", 
                    result.isAllowed(), result.getRemainingRequests());
            
            return response;
            
        } catch (Exception e) {
            log.error("Error checking rate limit for client: {}, identifier: {}", 
                    request.getClientId(), request.getIdentifier(), e);
            throw e;
        }
    }
}

