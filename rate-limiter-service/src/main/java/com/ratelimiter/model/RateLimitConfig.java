package com.ratelimiter.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "rate_limit_config", uniqueConstraints = {
    @UniqueConstraint(columnNames = "client_id")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RateLimitConfig {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @NotBlank(message = "Client ID is required")
    @Column(name = "client_id", unique = true, nullable = false)
    private String clientId;
    
    @NotBlank(message = "Algorithm type is required")
    @Column(name = "algorithm_type", nullable = false)
    private String algorithmType;
    
    @NotNull(message = "Max requests is required")
    @Min(value = 1, message = "Max requests must be at least 1")
    @Column(name = "max_requests", nullable = false)
    private Integer maxRequests;
    
    @NotNull(message = "Time window is required")
    @Min(value = 1, message = "Time window must be at least 1 second")
    @Column(name = "time_window_seconds", nullable = false)
    private Integer timeWindowSeconds;
    
    @Column(name = "burst_capacity")
    private Integer burstCapacity;
    
    @Column(name = "refill_rate")
    private Double refillRate;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}

