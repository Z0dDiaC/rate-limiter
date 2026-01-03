package com.ratelimiter.repository;

import com.ratelimiter.model.RateLimitRecord;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface RateLimitRepository extends JpaRepository<RateLimitRecord, Long> {
    
    /**
     * Find rate limit record by client ID and key with pessimistic locking for atomic operations
     * Used for distributed rate limiting to prevent race conditions
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM RateLimitRecord r WHERE r.clientId = :clientId AND r.key = :key")
    Optional<RateLimitRecord> findByClientIdAndKeyWithLock(
            @Param("clientId") String clientId, 
            @Param("key") String key
    );
    
    /**
     * Find rate limit record by client ID and key without locking
     * Used for read-only operations
     */
    Optional<RateLimitRecord> findByClientIdAndKey(String clientId, String key);
    
    /**
     * Delete old rate limit records that haven't been updated in a specified time
     * Useful for cleanup of stale records
     */
    @Modifying
    @Query("DELETE FROM RateLimitRecord r WHERE r.updatedAt < :cutoffTime")
    int deleteOldRecords(@Param("cutoffTime") LocalDateTime cutoffTime);
    
    /**
     * Count records for a specific client
     */
    long countByClientId(String clientId);
}

