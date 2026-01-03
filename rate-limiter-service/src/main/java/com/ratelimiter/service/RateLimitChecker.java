package com.ratelimiter.service;

import com.ratelimiter.algorithm.AlgorithmResult;
import com.ratelimiter.algorithm.RateLimitAlgorithm;
import com.ratelimiter.model.RateLimitConfig;
import com.ratelimiter.model.RateLimitRecord;
import com.ratelimiter.repository.RateLimitRepository;
import com.ratelimiter.util.AlgorithmFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Slf4j
@Service
@RequiredArgsConstructor
public class RateLimitChecker {
    
    private final RateLimitRepository rateLimitRepository;
    private final AlgorithmFactory algorithmFactory;
    
    /**
     * Check rate limit for a given key and configuration
     * Uses pessimistic locking for atomic operations in distributed scenarios
     * 
     * @param key The rate limit key (clientId:identifier)
     * @param clientId The client ID
     * @param config The rate limit configuration
     * @return AlgorithmResult with allowed status and updated state
     */
    @Transactional
    public AlgorithmResult checkLimit(String key, String clientId, RateLimitConfig config) {
        // Get algorithm for this configuration
        RateLimitAlgorithm algorithm = algorithmFactory.getAlgorithm(config.getAlgorithmType());
        
        // Load or create record with pessimistic lock for atomic operations
        RateLimitRecord record = rateLimitRepository
                .findByClientIdAndKeyWithLock(clientId, key)
                .orElse(null);
        
        // Execute algorithm
        AlgorithmResult result = algorithm.checkLimit(record, config);
        
        // Update or create record with new state
        if (record == null) {
            // Create new record
            record = RateLimitRecord.builder()
                    .clientId(clientId)
                    .key(key)
                    .algorithmType(config.getAlgorithmType())
                    .build();
        }
        
        // Update record state based on algorithm result
        updateRecordFromResult(record, result, config.getAlgorithmType());
        
        // Save record
        rateLimitRepository.save(record);
        
        log.debug("Rate limit check completed - key: {}, allowed: {}, remaining: {}", 
                key, result.isAllowed(), result.getRemainingRequests());
        
        return result;
    }
    
    /**
     * Update rate limit record from algorithm result
     */
    private void updateRecordFromResult(RateLimitRecord record, AlgorithmResult result, String algorithmType) {
        record.setUpdatedAt(LocalDateTime.now());
        
        switch (algorithmType) {
            case "TOKEN_BUCKET":
            case "LEAKY_BUCKET":
                record.setTokens(result.getTokens());
                record.setLastRefill(LocalDateTime.ofInstant(result.getLastRefill(), ZoneId.systemDefault()));
                break;
            case "FIXED_WINDOW":
            case "SLIDING_WINDOW":
                record.setCurrentCount(result.getCurrentCount());
                record.setWindowStart(LocalDateTime.ofInstant(result.getWindowStart(), ZoneId.systemDefault()));
                break;
            default:
                log.warn("Unknown algorithm type: {}", algorithmType);
        }
    }
}

