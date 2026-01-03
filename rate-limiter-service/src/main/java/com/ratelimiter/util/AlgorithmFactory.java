package com.ratelimiter.util;

import com.ratelimiter.algorithm.*;
import com.ratelimiter.config.RateLimiterConfig;
import com.ratelimiter.exception.RateLimitException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Component
@RequiredArgsConstructor
public class AlgorithmFactory {
    
    private final TokenBucketAlgorithm tokenBucketAlgorithm;
    private final FixedWindowAlgorithm fixedWindowAlgorithm;
    private final SlidingWindowAlgorithm slidingWindowAlgorithm;
    private final LeakyBucketAlgorithm leakyBucketAlgorithm;
    private final RateLimiterConfig rateLimiterConfig;
    
    private Map<String, RateLimitAlgorithm> algorithmMap;
    
    /**
     * Initialize algorithm map after all dependencies are injected
     */
    @jakarta.annotation.PostConstruct
    public void init() {
        algorithmMap = Stream.of(
                Map.entry("TOKEN_BUCKET", tokenBucketAlgorithm),
                Map.entry("FIXED_WINDOW", fixedWindowAlgorithm),
                Map.entry("SLIDING_WINDOW", slidingWindowAlgorithm),
                Map.entry("LEAKY_BUCKET", leakyBucketAlgorithm)
        ).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }
    
    /**
     * Get algorithm instance by type
     * 
     * @param algorithmType The algorithm type (TOKEN_BUCKET, FIXED_WINDOW, etc.)
     * @return RateLimitAlgorithm instance
     * @throws RateLimitException if algorithm type is unknown
     */
    public RateLimitAlgorithm getAlgorithm(String algorithmType) {
        if (algorithmType == null || algorithmType.isBlank()) {
            // Use default algorithm if not specified
            algorithmType = rateLimiterConfig.getDefaultAlgorithm();
            log.debug("No algorithm specified, using default: {}", algorithmType);
        }
        
        String normalizedType = algorithmType.toUpperCase().trim();
        RateLimitAlgorithm algorithm = algorithmMap.get(normalizedType);
        
        if (algorithm == null) {
            log.error("Unknown algorithm type: {}. Available algorithms: {}", 
                    algorithmType, algorithmMap.keySet());
            throw new RateLimitException(
                    String.format("Unknown algorithm type: %s. Available: %s", 
                            algorithmType, algorithmMap.keySet())
            );
        }
        
        return algorithm;
    }
    
    /**
     * Check if an algorithm type is supported
     */
    public boolean isSupported(String algorithmType) {
        if (algorithmType == null || algorithmType.isBlank()) {
            return false;
        }
        return algorithmMap.containsKey(algorithmType.toUpperCase().trim());
    }
    
    /**
     * Get all supported algorithm types
     */
    public java.util.Set<String> getSupportedAlgorithms() {
        return algorithmMap.keySet();
    }
}

