package com.ratelimiter.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Slf4j
@Component
public class RateLimitKeyGenerator {
    
    private static final String KEY_SEPARATOR = ":";
    private static final int MAX_KEY_LENGTH = 500; // Matches database column length
    
    /**
     * Generate a unique rate limit key from client ID and identifier
     * Format: {clientId}:{identifier}
     * 
     * @param clientId The client/service identifier
     * @param identifier The entity identifier (e.g., user ID, IP address)
     * @return Generated rate limit key
     * @throws IllegalArgumentException if inputs are null or empty
     */
    public String generateKey(String clientId, String identifier) {
        if (!StringUtils.hasText(clientId)) {
            throw new IllegalArgumentException("Client ID cannot be null or empty");
        }
        if (!StringUtils.hasText(identifier)) {
            throw new IllegalArgumentException("Identifier cannot be null or empty");
        }
        
        String key = clientId + KEY_SEPARATOR + identifier;
        
        if (key.length() > MAX_KEY_LENGTH) {
            log.warn("Generated key exceeds maximum length: {} (max: {})", key.length(), MAX_KEY_LENGTH);
            // Truncate if necessary, though this should rarely happen
            key = key.substring(0, MAX_KEY_LENGTH);
        }
        
        return key;
    }
    
    /**
     * Validate that a key is properly formatted
     */
    public boolean isValidKey(String key) {
        return StringUtils.hasText(key) && 
               key.contains(KEY_SEPARATOR) && 
               key.length() <= MAX_KEY_LENGTH;
    }
}

