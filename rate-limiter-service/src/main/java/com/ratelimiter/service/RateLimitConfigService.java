package com.ratelimiter.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.ratelimiter.config.RateLimiterConfig;
import com.ratelimiter.exception.RateLimitException;
import com.ratelimiter.model.RateLimitConfig;
import com.ratelimiter.repository.RateLimitConfigRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class RateLimitConfigService {
    
    private final RateLimitConfigRepository configRepository;
    private final Cache<String, RateLimitConfig> configCache;
    private final RateLimiterConfig rateLimiterConfig;
    
    /**
     * Get configuration for a client, with caching
     * Returns default configuration if client config doesn't exist
     */
    public RateLimitConfig getConfig(String clientId) {
        if (clientId == null || clientId.isBlank()) {
            throw new IllegalArgumentException("Client ID cannot be null or empty");
        }
        
        // Try cache first
        RateLimitConfig config = configCache.getIfPresent(clientId);
        if (config != null) {
            log.debug("Cache hit for client: {}", clientId);
            return config;
        }
        
        // Cache miss - query database
        log.debug("Cache miss for client: {}, querying database", clientId);
        config = configRepository.findByClientId(clientId)
                .orElseGet(() -> {
                    log.info("No configuration found for client: {}, using default", clientId);
                    return createDefaultConfig(clientId);
                });
        
        // Put in cache
        configCache.put(clientId, config);
        return config;
    }
    
    /**
     * Create or update configuration for a client
     */
    @Transactional
    public RateLimitConfig createOrUpdateConfig(String clientId, RateLimitConfig config) {
        if (clientId == null || clientId.isBlank()) {
            throw new IllegalArgumentException("Client ID cannot be null or empty");
        }
        
        config.setClientId(clientId);
        
        // Check if config exists
        RateLimitConfig existing = configRepository.findByClientId(clientId).orElse(null);
        
        if (existing != null) {
            // Update existing
            existing.setAlgorithmType(config.getAlgorithmType());
            existing.setMaxRequests(config.getMaxRequests());
            existing.setTimeWindowSeconds(config.getTimeWindowSeconds());
            existing.setBurstCapacity(config.getBurstCapacity());
            existing.setRefillRate(config.getRefillRate());
            existing.setUpdatedAt(LocalDateTime.now());
            
            RateLimitConfig saved = configRepository.save(existing);
            // Invalidate cache
            configCache.invalidate(clientId);
            log.info("Updated configuration for client: {}", clientId);
            return saved;
        } else {
            // Create new
            config.setCreatedAt(LocalDateTime.now());
            config.setUpdatedAt(LocalDateTime.now());
            RateLimitConfig saved = configRepository.save(config);
            // Put in cache
            configCache.put(clientId, saved);
            log.info("Created configuration for client: {}", clientId);
            return saved;
        }
    }
    
    /**
     * Delete configuration for a client
     */
    @Transactional
    public void deleteConfig(String clientId) {
        if (clientId == null || clientId.isBlank()) {
            throw new IllegalArgumentException("Client ID cannot be null or empty");
        }
        
        if (configRepository.existsByClientId(clientId)) {
            configRepository.deleteByClientId(clientId);
            configCache.invalidate(clientId);
            log.info("Deleted configuration for client: {}", clientId);
        } else {
            throw new EntityNotFoundException("Configuration not found for client: " + clientId);
        }
    }
    
    /**
     * Create default configuration for a client
     */
    private RateLimitConfig createDefaultConfig(String clientId) {
        String defaultAlgorithm = rateLimiterConfig.getDefaultAlgorithm();
        
        // Default values
        int defaultMaxRequests = 100;
        int defaultTimeWindowSeconds = 60;
        Integer defaultBurstCapacity = defaultAlgorithm.equals("TOKEN_BUCKET") ? 150 : null;
        Double defaultRefillRate = defaultAlgorithm.equals("TOKEN_BUCKET") ? 2.0 : null;
        
        return RateLimitConfig.builder()
                .clientId(clientId)
                .algorithmType(defaultAlgorithm)
                .maxRequests(defaultMaxRequests)
                .timeWindowSeconds(defaultTimeWindowSeconds)
                .burstCapacity(defaultBurstCapacity)
                .refillRate(defaultRefillRate)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }
}

