package com.ratelimiter.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "rate_limit_record", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"client_id", "key"})
}, indexes = {
    @Index(name = "idx_rate_limit_record_client_id", columnList = "client_id"),
    @Index(name = "idx_rate_limit_record_key", columnList = "key"),
    @Index(name = "idx_rate_limit_record_updated_at", columnList = "updated_at")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RateLimitRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "client_id", nullable = false)
    private String clientId;
    
    @Column(name = "key", nullable = false, length = 500)
    private String key;
    
    @Column(name = "algorithm_type", nullable = false)
    private String algorithmType;
    
    @Column(name = "current_count")
    @Builder.Default
    private Integer currentCount = 0;
    
    @Column(name = "window_start")
    private LocalDateTime windowStart;
    
    @Column(name = "tokens")
    private Double tokens;
    
    @Column(name = "last_refill")
    private LocalDateTime lastRefill;
    
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
    
    @PrePersist
    protected void onCreate() {
        if (updatedAt == null) {
            updatedAt = LocalDateTime.now();
        }
        if (currentCount == null) {
            currentCount = 0;
        }
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}

