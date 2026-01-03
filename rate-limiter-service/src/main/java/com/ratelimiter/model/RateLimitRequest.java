package com.ratelimiter.model;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RateLimitRequest {
    @NotBlank(message = "Client ID is required")
    private String clientId;
    
    @NotBlank(message = "Identifier is required")
    private String identifier;
    
    private String algorithm; // Optional, uses client's default if not provided
}

