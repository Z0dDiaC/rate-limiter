# Phase 5+ Implementation Plan

## Overview

This document outlines the implementation plan for Phase 5 and beyond of the Rate Limiter Microservice. Phases 1-4 have been completed, providing the foundation, utilities, algorithms, and service layer.

## Current Status

✅ **Phase 1**: Foundation & Infrastructure - COMPLETED
✅ **Phase 2**: Core Utilities - COMPLETED
✅ **Phase 3**: Rate Limiting Algorithms - COMPLETED
✅ **Phase 4**: Service Layer - COMPLETED
🟡 **Phase 5**: API Layer - IN PROGRESS
  - ✅ 5.1 RateLimiterController Implementation - COMPLETED
  - ✅ 5.3 API Documentation Setup - COMPLETED
  - ❌ 5.2 HealthController Implementation - PENDING (Optional)
  - ❌ 5.4 Request/Response DTOs Enhancement - PENDING
❌ **Phase 6**: Testing - PENDING
❌ **Phase 7**: Enhancements & Polish - PENDING
❌ **Phase 8**: Deployment Preparation - PENDING

---

## Phase 5: API Layer (Priority: MEDIUM)

### Goal
Expose REST endpoints for rate limiting operations and configuration management.

### Tasks

#### 5.1 RateLimiterController Implementation ✅ COMPLETED

**File**: `src/main/java/com/ratelimiter/controller/RateLimiterController.java`

**Status**: ✅ **COMPLETED**
- All 4 endpoints implemented
- Swagger/OpenAPI annotations added
- Request validation with @Valid
- Proper error handling
- Request/response logging

**Endpoints to Implement**:

1. **POST /api/v1/rate-limit/check**
   - **Purpose**: Check if a request should be allowed
   - **Request Body**: `RateLimitRequest` (clientId, identifier, algorithm)
   - **Response**: `RateLimitResponse` (allowed, remainingRequests, resetTime)
   - **Status Codes**:
     - 200 OK: Request processed successfully
     - 400 Bad Request: Invalid request parameters
     - 429 Too Many Requests: Rate limit exceeded (optional, can use 200 with allowed=false)
   - **Validation**: Use `@Valid` annotation
   - **Documentation**: Add Swagger/OpenAPI annotations

2. **GET /api/v1/rate-limit/config/{clientId}**
   - **Purpose**: Retrieve rate limit configuration for a client
   - **Path Variable**: `clientId`
   - **Response**: `RateLimitConfig`
   - **Status Codes**:
     - 200 OK: Configuration found
     - 404 Not Found: Configuration not found
   - **Documentation**: Add Swagger/OpenAPI annotations

3. **PUT /api/v1/rate-limit/config/{clientId}**
   - **Purpose**: Create or update rate limit configuration
   - **Path Variable**: `clientId`
   - **Request Body**: `RateLimitConfig` (algorithmType, maxRequests, timeWindowSeconds, etc.)
   - **Response**: `RateLimitConfig` (updated/created)
   - **Status Codes**:
     - 200 OK: Configuration updated
     - 201 Created: Configuration created
     - 400 Bad Request: Invalid configuration
   - **Validation**: Use `@Valid` annotation
   - **Documentation**: Add Swagger/OpenAPI annotations

4. **DELETE /api/v1/rate-limit/config/{clientId}**
   - **Purpose**: Delete rate limit configuration
   - **Path Variable**: `clientId`
   - **Response**: 204 No Content
   - **Status Codes**:
     - 204 No Content: Successfully deleted
     - 404 Not Found: Configuration not found

**Implementation Details**:
- Inject `RateLimiterService` and `RateLimitConfigService`
- Use `@RestController` annotation
- Add `@RequestMapping("/api/v1/rate-limit")` at class level
- Implement proper error handling (delegates to GlobalExceptionHandler)
- Add request/response logging
- Use `@io.swagger.v3.oas.annotations` for API documentation

**Example Structure**:
```java
@RestController
@RequestMapping("/api/v1/rate-limit")
@Tag(name = "Rate Limiter", description = "Rate limiting API endpoints")
@RequiredArgsConstructor
public class RateLimiterController {
    
    private final RateLimiterService rateLimiterService;
    private final RateLimitConfigService configService;
    
    @PostMapping("/check")
    @Operation(summary = "Check rate limit", description = "Check if a request is allowed")
    public ResponseEntity<RateLimitResponse> checkRateLimit(
            @Valid @RequestBody RateLimitRequest request) {
        // Implementation
    }
    
    // Other endpoints...
}
```

#### 5.2 HealthController Implementation (Optional)

**File**: `src/main/java/com/ratelimiter/controller/HealthController.java`

**Note**: Spring Boot Actuator already provides `/actuator/health`, but we can add custom health checks if needed.

**Optional Endpoints**:
- Custom health check endpoint if Actuator is insufficient
- Database connectivity check
- Algorithm health check

**Implementation**:
- Can be minimal or removed if Actuator is sufficient
- If implemented, use `@GetMapping("/health")` or similar

#### 5.3 API Documentation Setup ✅ COMPLETED

**Configuration**: Add to `application.yml`
```yaml
springdoc:
  api-docs:
    path: /api-docs
  swagger-ui:
    path: /swagger-ui.html
    enabled: true
```

**Status**: ✅ **COMPLETED**
- Swagger configuration added to application.yml
- `@Tag` added on controller class
- `@Operation` added on all endpoint methods
- `@ApiResponse` added for response documentation
- `@Parameter` added for path variables

#### 5.4 Request/Response DTOs Enhancement

**Files to Review**:
- `RateLimitRequest.java` - Already has validation
- `RateLimitResponse.java` - May need additional fields
- Consider creating separate DTOs for configuration operations

**Optional DTOs**:
- `CreateConfigRequest.java` - For creating configurations
- `UpdateConfigRequest.java` - For updating configurations
- `ConfigResponse.java` - For configuration responses

---

## Phase 6: Testing (Priority: HIGH)

### Goal
Ensure reliability and correctness through comprehensive testing.

### Tasks

#### 6.1 Unit Tests

**Directory**: `src/test/java/com/ratelimiter/`

**6.1.1 Algorithm Tests**

**Files to Create**:
- `algorithm/TokenBucketAlgorithmTest.java`
- `algorithm/FixedWindowAlgorithmTest.java`
- `algorithm/SlidingWindowAlgorithmTest.java`
- `algorithm/LeakyBucketAlgorithmTest.java`

**Test Cases for Each Algorithm**:
- Test with null record (first request)
- Test with existing record
- Test rate limit exceeded scenario
- Test token/window refill logic
- Test boundary conditions
- Test concurrent scenarios (if applicable)

**Example Structure**:
```java
@ExtendWith(MockitoExtension.class)
class TokenBucketAlgorithmTest {
    
    private TokenBucketAlgorithm algorithm;
    
    @Test
    void testFirstRequest_ShouldAllow() {
        // Test first request with full bucket
    }
    
    @Test
    void testTokenRefill_ShouldRefillCorrectly() {
        // Test token refilling over time
    }
    
    // More tests...
}
```

**6.1.2 Service Layer Tests**

**Files to Create**:
- `service/RateLimiterServiceTest.java`
- `service/RateLimitCheckerTest.java`
- `service/RateLimitConfigServiceTest.java`

**Test Cases**:
- Mock repository dependencies
- Test service orchestration
- Test error handling
- Test caching behavior (for ConfigService)
- Test transaction handling

**6.1.3 Utility Tests**

**Files to Create**:
- `util/RateLimitKeyGeneratorTest.java`
- `util/AlgorithmFactoryTest.java`

**Test Cases**:
- Key generation validation
- Algorithm factory mapping
- Error handling for invalid inputs

**6.1.4 Repository Tests**

**Files to Create**:
- `repository/RateLimitRepositoryTest.java`
- `repository/RateLimitConfigRepositoryTest.java`

**Test Cases**:
- Custom query methods
- Locking behavior
- Cleanup operations

#### 6.2 Integration Tests

**Directory**: `src/test/java/com/ratelimiter/integration/`

**6.2.1 Testcontainers Setup**

**File**: `integration/PostgreSQLTestContainer.java` or use `@Testcontainers` annotation

**Configuration**:
- Use Testcontainers for PostgreSQL
- Configure test database in `application-test.yml`
- Set up database before tests, tear down after

**Dependencies** (already in build.gradle):
- `org.testcontainers:junit-jupiter`
- `org.testcontainers:postgresql`

**6.2.2 Integration Test Files**

**Files to Create**:
- `integration/RateLimiterIntegrationTest.java`
- `integration/RateLimitConfigIntegrationTest.java`
- `integration/DistributedRateLimitingTest.java`

**Test Cases**:
- Full request flow from controller to database
- Database transaction behavior
- Concurrent request handling
- Distributed rate limiting (multiple instances)
- Configuration management end-to-end

**Example Structure**:
```java
@SpringBootTest
@Testcontainers
@AutoConfigureMockMvc
class RateLimiterIntegrationTest {
    
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine")
            .withDatabaseName("ratelimiter_test")
            .withUsername("test")
            .withPassword("test");
    
    @Autowired
    private MockMvc mockMvc;
    
    @Test
    void testRateLimitCheck_EndToEnd() {
        // Full integration test
    }
}
```

**6.2.3 Database Transaction Tests**

**Test Cases**:
- Transaction rollback on errors
- Pessimistic locking behavior
- Concurrent update handling

#### 6.3 API Tests

**Files to Create**:
- `controller/RateLimiterControllerTest.java`

**Test Cases**:
- All endpoint tests using MockMvc
- Request validation
- Error response handling
- Status code verification
- Response body validation

**Example Structure**:
```java
@WebMvcTest(RateLimiterController.class)
class RateLimiterControllerTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @MockBean
    private RateLimiterService rateLimiterService;
    
    @Test
    void testCheckRateLimit_ShouldReturn200() throws Exception {
        // Test endpoint
    }
}
```

#### 6.4 Load Tests (Optional)

**Tools**: JMeter or Gatling

**Scenarios**:
- High concurrent request rate
- Distributed rate limiting verification
- Database connection pool stress test
- Cache performance under load

**Files to Create** (if using Gatling):
- `src/test/resources/gatling/` directory
- Gatling simulation files

---

## Phase 7: Enhancements & Polish (Priority: MEDIUM)

### Goal
Add production-ready features for monitoring, logging, and documentation.

### Tasks

#### 7.1 Metrics & Monitoring

**7.1.1 Custom Metrics**

**File**: Create `config/MetricsConfig.java` or add to existing config

**Metrics to Track**:
- Request rate (requests per second)
- Rejection rate (rate limit violations)
- Latency percentiles (P50, P95, P99)
- Algorithm distribution (which algorithms are used)
- Cache hit/miss rates
- Database connection pool metrics

**Implementation**:
- Use Micrometer `MeterRegistry`
- Add `@Timed` annotations on service methods
- Create custom meters for business metrics
- Expose via `/actuator/metrics`

**Example**:
```java
@Component
@RequiredArgsConstructor
public class RateLimiterMetrics {
    
    private final MeterRegistry meterRegistry;
    private final Counter requestsCounter;
    private final Counter rejectionsCounter;
    
    public void recordRequest(String algorithmType) {
        requestsCounter.increment();
        meterRegistry.counter("ratelimiter.requests", "algorithm", algorithmType).increment();
    }
    
    public void recordRejection(String algorithmType) {
        rejectionsCounter.increment();
        meterRegistry.counter("ratelimiter.rejections", "algorithm", algorithmType).increment();
    }
}
```

**7.1.2 Health Indicators**

**File**: `health/RateLimiterHealthIndicator.java`

**Checks**:
- Database connectivity
- Cache health
- Algorithm availability

**Implementation**:
- Implement `HealthIndicator` interface
- Register custom health checks

#### 7.2 Logging

**7.2.1 Structured Logging**

**Enhancements**:
- Add correlation IDs to requests
- Use structured logging format (JSON in production)
- Add MDC (Mapped Diagnostic Context) for request tracing

**Implementation**:
- Create `filter/CorrelationIdFilter.java` for correlation IDs
- Configure logback for JSON output in production
- Add logging to key operations

**File**: `filter/CorrelationIdFilter.java`
```java
@Component
public class CorrelationIdFilter implements Filter {
    
    private static final String CORRELATION_ID_HEADER = "X-Correlation-Id";
    
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, 
                        FilterChain chain) throws IOException, ServletException {
        // Generate or extract correlation ID
        // Add to MDC
    }
}
```

**7.2.2 Log Levels Configuration**

**Update**: `logback-spring.xml`
- Configure different log levels per environment
- Add file appenders for production
- Configure log rotation

#### 7.3 Documentation

**7.3.1 JavaDoc Comments**

**Files to Add JavaDoc**:
- All public classes and methods
- Algorithm implementations
- Service layer methods
- Complex utility methods

**7.3.2 README Updates**

**File**: `README.md`

**Sections to Add**:
- API usage examples
- Configuration examples
- Deployment instructions
- Troubleshooting guide
- Performance tuning tips

**7.3.3 API Documentation**

**Enhancements**:
- Complete Swagger/OpenAPI annotations
- Add example requests/responses
- Document error codes
- Add authentication documentation (if applicable)

---

## Phase 8: Deployment Preparation (Priority: LOW)

### Goal
Prepare for production deployment with Docker, Kubernetes, and CI/CD.

### Tasks

#### 8.1 Docker

**8.1.1 Dockerfile Review**

**File**: `docker/Dockerfile`

**Tasks**:
- Test Docker build locally
- Verify multi-stage build works
- Test health checks
- Optimize image size
- Test with different base images

**8.1.2 Docker Compose Testing**

**File**: `docker/docker-compose.yml`

**Tasks**:
- Test local development setup
- Verify PostgreSQL connection
- Test service startup
- Verify health checks work
- Test service restart scenarios

**Commands to Test**:
```bash
docker-compose -f docker/docker-compose.yml up -d
docker-compose -f docker/docker-compose.yml logs -f
docker-compose -f docker/docker-compose.yml down
```

#### 8.2 Kubernetes

**8.2.1 Deployment Testing**

**Files to Test**:
- `k8s/deployment.yaml`
- `k8s/service.yaml`
- `k8s/configmap.yaml`
- `k8s/secret.yaml`
- `k8s/ingress.yaml`

**Tasks**:
- Test deployment in local Kubernetes (minikube/kind)
- Verify ConfigMap and Secrets work
- Test service discovery
- Test scaling (manual and HPA)
- Verify health checks and probes
- Test rolling updates

**8.2.2 Helm Chart Testing**

**Directory**: `helm/rate-limiter/`

**Tasks**:
- Test Helm chart installation
- Test with different values
- Test upgrade scenarios
- Test rollback scenarios
- Verify all templates render correctly

**Commands**:
```bash
helm install rate-limiter ./helm/rate-limiter
helm upgrade rate-limiter ./helm/rate-limiter
helm uninstall rate-limiter
```

#### 8.3 CI/CD

**8.3.1 GitHub Actions Enhancement**

**File**: `.github/workflows/ci-cd.yml`

**Tasks**:
- Test build pipeline
- Add Docker image building
- Add image push to registry
- Add deployment to staging
- Add smoke tests
- Add production deployment (with approval)

**Enhancements**:
- Add matrix builds for different Java versions
- Add security scanning
- Add code coverage reporting
- Add performance testing in pipeline

**8.3.2 Pipeline Stages**

**Stages to Implement**:
1. **Build**: Compile and test
2. **Unit Tests**: Run unit tests
3. **Integration Tests**: Run integration tests with Testcontainers
4. **Build Docker Image**: Create Docker image
5. **Push to Registry**: Push to container registry
6. **Deploy to Staging**: Deploy to staging environment
7. **Smoke Tests**: Run smoke tests
8. **Deploy to Production**: Manual approval required

#### 8.4 Production Readiness Checklist

**Items to Verify**:
- [ ] Database connection pooling tuned
- [ ] JVM memory settings configured
- [ ] Graceful shutdown implemented
- [ ] Health checks working
- [ ] Metrics exposed
- [ ] Logging configured
- [ ] Error handling comprehensive
- [ ] Security considerations addressed
- [ ] Documentation complete
- [ ] Load testing completed
- [ ] Disaster recovery plan
- [ ] Monitoring and alerting setup

---

## Implementation Order Recommendation

### Week 1: API Layer (Phase 5)
1. Implement RateLimiterController with all endpoints
2. Add Swagger/OpenAPI documentation
3. Test endpoints manually using Postman/curl

### Week 2: Unit Tests (Phase 6.1)
1. Algorithm unit tests
2. Service layer unit tests
3. Utility and repository tests

### Week 3: Integration Tests (Phase 6.2)
1. Set up Testcontainers
2. Write integration tests
3. Test distributed scenarios

### Week 4: Enhancements (Phase 7)
1. Add custom metrics
2. Implement structured logging
3. Complete documentation

### Week 5: Deployment (Phase 8)
1. Test Docker setup
2. Test Kubernetes deployment
3. Set up CI/CD pipeline

---

## Key Files to Create/Modify

### Phase 5
- `src/main/java/com/ratelimiter/controller/RateLimiterController.java` - Implement
- `src/main/java/com/ratelimiter/controller/HealthController.java` - Optional implementation
- `src/main/resources/application.yml` - Add Swagger config

### Phase 6
- `src/test/java/com/ratelimiter/algorithm/*Test.java` - Algorithm tests
- `src/test/java/com/ratelimiter/service/*Test.java` - Service tests
- `src/test/java/com/ratelimiter/util/*Test.java` - Utility tests
- `src/test/java/com/ratelimiter/integration/*IntegrationTest.java` - Integration tests
- `src/test/java/com/ratelimiter/controller/*Test.java` - API tests

### Phase 7
- `src/main/java/com/ratelimiter/config/MetricsConfig.java` - Metrics setup
- `src/main/java/com/ratelimiter/filter/CorrelationIdFilter.java` - Correlation IDs
- `src/main/resources/logback-spring.xml` - Enhanced logging config
- `README.md` - Enhanced documentation

### Phase 8
- `docker/Dockerfile` - Test and optimize
- `docker/docker-compose.yml` - Test locally
- `k8s/*.yaml` - Test in Kubernetes
- `.github/workflows/ci-cd.yml` - Enhance pipeline

---

## Dependencies Already Included

The following dependencies are already in `build.gradle`:
- Spring Boot Starter Web ✅
- Spring Boot Starter Data JPA ✅
- Spring Boot Starter Actuator ✅
- Spring Boot Starter Validation ✅
- Testcontainers ✅
- Mockito ✅
- SpringDoc OpenAPI ✅
- Micrometer ✅
- Caffeine ✅

No additional dependencies needed for Phase 5+ implementation.

---

## Testing Strategy

1. **Start with Unit Tests**: Test individual components in isolation
2. **Then Integration Tests**: Test component interactions
3. **Finally API Tests**: Test end-to-end through HTTP
4. **Load Tests**: Optional but recommended for production

---

## Notes

- All phases can be worked on in parallel by different team members
- Phase 5 (API Layer) is the minimum needed for a working service
- Phase 6 (Testing) is critical for production readiness
- Phase 7 (Enhancements) can be done incrementally
- Phase 8 (Deployment) can be done in parallel with other phases

---

**Last Updated**: 2024-01-01
**Status**: Planning Document
**Next Steps**: Begin Phase 5 implementation

