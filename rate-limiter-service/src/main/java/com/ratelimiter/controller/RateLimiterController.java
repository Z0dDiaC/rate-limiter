package com.ratelimiter.controller;

import com.ratelimiter.model.RateLimitConfig;
import com.ratelimiter.model.RateLimitRequest;
import com.ratelimiter.model.RateLimitResponse;
import com.ratelimiter.service.RateLimitConfigService;
import com.ratelimiter.service.RateLimiterService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/v1/rate-limit")
@Tag(name = "Rate Limiter", description = "Rate limiting API endpoints for checking and managing rate limits")
@RequiredArgsConstructor
public class RateLimiterController {
    
    private final RateLimiterService rateLimiterService;
    private final RateLimitConfigService configService;
    
    /**
     * Check if a request is allowed based on rate limiting rules
     */
    @PostMapping("/check")
    @Operation(
            summary = "Check rate limit",
            description = "Check if a request should be allowed based on the configured rate limiting rules. " +
                         "Returns whether the request is allowed, remaining requests, and reset time."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Request processed successfully",
                    content = @Content(schema = @Schema(implementation = RateLimitResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid request parameters"
            ),
            @ApiResponse(
                    responseCode = "429",
                    description = "Rate limit exceeded (optional, may return 200 with allowed=false)"
            )
    })
    public ResponseEntity<RateLimitResponse> checkRateLimit(
            @Valid @RequestBody RateLimitRequest request) {
        log.info("Rate limit check request - clientId: {}, identifier: {}", 
                request.getClientId(), request.getIdentifier());
        
        RateLimitResponse response = rateLimiterService.checkRateLimit(request);
        
        HttpStatus status = response.isAllowed() 
                ? HttpStatus.OK 
                : HttpStatus.TOO_MANY_REQUESTS;
        
        return ResponseEntity.status(status).body(response);
    }
    
    /**
     * Retrieve rate limit configuration for a client
     */
    @GetMapping("/config/{clientId}")
    @Operation(
            summary = "Get rate limit configuration",
            description = "Retrieve the rate limit configuration for a specific client. " +
                         "Returns default configuration if client config doesn't exist."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Configuration found",
                    content = @Content(schema = @Schema(implementation = RateLimitConfig.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Configuration not found"
            )
    })
    public ResponseEntity<RateLimitConfig> getConfig(
            @Parameter(description = "Client identifier", required = true)
            @PathVariable String clientId) {
        log.info("Get configuration request - clientId: {}", clientId);
        
        RateLimitConfig config = configService.getConfig(clientId);
        return ResponseEntity.ok(config);
    }
    
    /**
     * Create or update rate limit configuration for a client
     */
    @PutMapping("/config/{clientId}")
    @Operation(
            summary = "Create or update rate limit configuration",
            description = "Create a new rate limit configuration or update an existing one for a client. " +
                         "If the configuration exists, it will be updated; otherwise, a new one will be created."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Configuration updated successfully",
                    content = @Content(schema = @Schema(implementation = RateLimitConfig.class))
            ),
            @ApiResponse(
                    responseCode = "201",
                    description = "Configuration created successfully",
                    content = @Content(schema = @Schema(implementation = RateLimitConfig.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid configuration"
            )
    })
    public ResponseEntity<RateLimitConfig> createOrUpdateConfig(
            @Parameter(description = "Client identifier", required = true)
            @PathVariable String clientId,
            @Valid @RequestBody RateLimitConfig config) {
        log.info("Create/update configuration request - clientId: {}", clientId);
        
        // Check if config exists to determine status code
        boolean exists = configService.getConfig(clientId) != null;
        
        RateLimitConfig savedConfig = configService.createOrUpdateConfig(clientId, config);
        
        HttpStatus status = exists ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(savedConfig);
    }
    
    /**
     * Delete rate limit configuration for a client
     */
    @DeleteMapping("/config/{clientId}")
    @Operation(
            summary = "Delete rate limit configuration",
            description = "Delete the rate limit configuration for a specific client. " +
                         "After deletion, the client will use default configuration."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "204",
                    description = "Configuration deleted successfully"
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Configuration not found"
            )
    })
    public ResponseEntity<Void> deleteConfig(
            @Parameter(description = "Client identifier", required = true)
            @PathVariable String clientId) {
        log.info("Delete configuration request - clientId: {}", clientId);
        
        configService.deleteConfig(clientId);
        return ResponseEntity.noContent().build();
    }
}

