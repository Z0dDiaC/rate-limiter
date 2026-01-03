package com.ratelimiter.repository;

import com.ratelimiter.model.RateLimitConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RateLimitConfigRepository extends JpaRepository<RateLimitConfig, Long> {
    
    /**
     * Find rate limit configuration by client ID
     * This is the primary lookup method for retrieving client-specific configurations
     */
    Optional<RateLimitConfig> findByClientId(String clientId);
    
    /**
     * Check if a configuration exists for a client
     */
    boolean existsByClientId(String clientId);
    
    /**
     * Delete configuration by client ID
     */
    void deleteByClientId(String clientId);
}

