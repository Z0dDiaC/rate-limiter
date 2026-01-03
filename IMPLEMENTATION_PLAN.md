# Rate Limiter Microservice - Implementation Plan

## Architecture Overview

The rate limiter will be a standalone microservice that other services can call via HTTP to check if a request should be allowed. It supports multiple algorithms, distributed rate limiting using PostgreSQL, and includes comprehensive monitoring.

### System Flow

```
Client Request → Rate Limiter Service → Algorithm Check → PostgreSQL → Response (Allow/Deny)
```

## Technology Stack

- **Backend**: Spring Boot 3.x (Java 17+)
- **Database**: PostgreSQL 15+
- **Build Tool**: Maven or Gradle (Gradle recommended for better dependency management)
- **Testing**: JUnit 5, Mockito, Testcontainers (for integration tests)
- **API Documentation**: SpringDoc OpenAPI (Swagger)
- **Monitoring**: Spring Boot Actuator, Micrometer, Prometheus metrics
- **Logging**: SLF4J with Logback
- **Configuration**: Spring Cloud Config (optional) or application properties
- **Containerization**: Docker
- **Orchestration**: Kubernetes (with Helm charts)
- **CI/CD**: GitHub Actions / GitLab CI (suggested)

## Project Structure

```
rate-limiter-service/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/
│   │   │       └── ratelimiter/
│   │   │           ├── RateLimiterApplication.java
│   │   │           ├── config/
│   │   │           │   ├── RateLimiterConfig.java
│   │   │           │   ├── DatabaseConfig.java
│   │   │           │   └── WebConfig.java
│   │   │           ├── controller/
│   │   │           │   ├── RateLimiterController.java
│   │   │           │   └── HealthController.java
│   │   │           ├── service/
│   │   │           │   ├── RateLimiterService.java
│   │   │           │   ├── RateLimitChecker.java
│   │   │           │   └── RateLimitConfigService.java
│   │   │           ├── algorithm/
│   │   │           │   ├── RateLimitAlgorithm.java (interface)
│   │   │           │   ├── TokenBucketAlgorithm.java
│   │   │           │   ├── SlidingWindowAlgorithm.java
│   │   │           │   ├── FixedWindowAlgorithm.java
│   │   │           │   └── LeakyBucketAlgorithm.java
│   │   │           ├── repository/
│   │   │           │   ├── RateLimitRepository.java
│   │   │           │   └── RateLimitConfigRepository.java
│   │   │           ├── model/
│   │   │           │   ├── RateLimitRequest.java
│   │   │           │   ├── RateLimitResponse.java
│   │   │           │   ├── RateLimitConfig.java
│   │   │           │   └── RateLimitRecord.java
│   │   │           ├── exception/
│   │   │           │   ├── RateLimitException.java
│   │   │           │   └── GlobalExceptionHandler.java
│   │   │           └── util/
│   │   │               ├── AlgorithmFactory.java
│   │   │               └── RateLimitKeyGenerator.java
│   │   └── resources/
│   │       ├── application.yml
│   │       ├── application-dev.yml
│   │       ├── application-prod.yml
│   │       ├── db/migration/ (Flyway migrations)
│   │       │   ├── V1__create_rate_limit_tables.sql
│   │       │   └── V2__create_indexes.sql
│   │       └── logback-spring.xml
│   └── test/
│       ├── java/
│       │   └── com/ratelimiter/
│       │       ├── controller/
│       │       ├── service/
│       │       ├── algorithm/
│       │       └── integration/
│       └── resources/
│           └── application-test.yml
├── docker/
│   ├── Dockerfile
│   └── docker-compose.yml
├── k8s/
│   ├── deployment.yaml
│   ├── service.yaml
│   ├── configmap.yaml
│   ├── secret.yaml
│   └── ingress.yaml
├── helm/
│   └── rate-limiter/
│       ├── Chart.yaml
│       ├── values.yaml
│       └── templates/
├── .github/
│   └── workflows/
│       └── ci-cd.yml
├── build.gradle (or pom.xml)
├── settings.gradle
├── .gitignore
├── README.md
└── .dockerignore
```

## Database Schema

### Tables

**rate_limit_config**
- `id` (BIGSERIAL PRIMARY KEY)
- `client_id` (VARCHAR, UNIQUE) - Identifier for the client/service
- `algorithm_type` (VARCHAR) - TOKEN_BUCKET, SLIDING_WINDOW, FIXED_WINDOW, LEAKY_BUCKET
- `max_requests` (INTEGER) - Maximum requests allowed
- `time_window_seconds` (INTEGER) - Time window in seconds
- `burst_capacity` (INTEGER, nullable) - For token bucket
- `refill_rate` (DOUBLE, nullable) - Tokens per second
- `created_at` (TIMESTAMP)
- `updated_at` (TIMESTAMP)

**rate_limit_record**
- `id` (BIGSERIAL PRIMARY KEY)
- `client_id` (VARCHAR, INDEXED) - Identifier for the client/service
- `key` (VARCHAR, INDEXED) - Composite key (client_id + identifier)
- `algorithm_type` (VARCHAR)
- `current_count` (INTEGER)
- `window_start` (TIMESTAMP)
- `tokens` (DOUBLE, nullable) - For token bucket
- `last_refill` (TIMESTAMP, nullable)
- `updated_at` (TIMESTAMP)
- UNIQUE constraint on (client_id, key)

## Core Components

### 1. Rate Limiting Algorithms

**Interface**: `RateLimitAlgorithm`
- `boolean isAllowed(String key, RateLimitConfig config)`
- `void reset(String key)`

**Implementations**:
- **TokenBucketAlgorithm**: Maintains tokens, refills at fixed rate
- **SlidingWindowAlgorithm**: Uses time-based sliding window with PostgreSQL
- **FixedWindowAlgorithm**: Fixed time windows (e.g., per minute)
- **LeakyBucketAlgorithm**: Fixed output rate, queue-based

### 2. API Endpoints

**POST /api/v1/rate-limit/check**
```json
Request: {
  "clientId": "service-a",
  "identifier": "user-123",
  "algorithm": "TOKEN_BUCKET" // optional, uses default if not provided
}

Response: {
  "allowed": true,
  "remainingRequests": 99,
  "resetTime": "2024-01-01T12:00:00Z"
}
```

**GET /api/v1/rate-limit/config/{clientId}** - Get configuration
**PUT /api/v1/rate-limit/config/{clientId}** - Update configuration
**GET /actuator/health** - Health check
**GET /actuator/metrics** - Prometheus metrics

### 3. Service Layer

- **RateLimiterService**: Main orchestration service
- **RateLimitChecker**: Algorithm execution and database operations
- **RateLimitConfigService**: Configuration management

### 4. Database Operations

Use PostgreSQL with:
- Optimistic locking for concurrent updates
- Connection pooling (HikariCP)
- Transaction management
- Indexes on frequently queried columns

## Implementation Phases

### Current Status
✅ Project structure created
✅ Architecture documentation completed
✅ Database migrations created
❌ Core implementation pending

### Phase 1: Foundation & Infrastructure (Priority: HIGH)
**Goal**: Set up the foundation so the application can run and connect to the database

1. **Database Setup & Testing**
   - Verify PostgreSQL connection
   - Test Flyway migrations
   - Ensure tables are created correctly
   - Test database connectivity from application

2. **Enhance Model Classes**
   - Add Lombok annotations to reduce boilerplate
   - Add JPA annotations (@Entity, @Table, etc.)
   - Add validation annotations
   - Add @PrePersist/@PreUpdate for timestamps

3. **Repository Layer Implementation**
   - Implement custom query methods in RateLimitRepository
   - Implement custom query methods in RateLimitConfigRepository
   - Add methods for atomic operations (SELECT FOR UPDATE)
   - Add findByClientIdAndKey method

4. **Configuration Classes**
   - Implement RateLimiterConfig with cache setup (Caffeine)
   - Configure DatabaseConfig with connection pooling
   - Set up WebConfig (CORS, interceptors if needed)

### Phase 2: Core Utilities (Priority: HIGH)
**Goal**: Build the utility layer that other components depend on

1. **RateLimitKeyGenerator**
   - Implement key generation logic
   - Add validation
   - Add unit tests

2. **AlgorithmFactory**
   - Implement factory pattern
   - Map algorithm types to implementations
   - Handle default algorithm fallback
   - Add error handling for unknown algorithms

3. **Exception Handling**
   - Implement GlobalExceptionHandler
   - Add proper error responses
   - Add logging for exceptions
   - Map exceptions to HTTP status codes

### Phase 3: Rate Limiting Algorithms (Priority: HIGH)
**Goal**: Implement at least one algorithm fully to establish the pattern

1. **Start with TokenBucketAlgorithm** (Recommended first)
   - Implement token bucket logic
   - Handle token refilling
   - Integrate with database for state persistence
   - Calculate remaining tokens
   - Handle concurrent updates

2. **Implement FixedWindowAlgorithm** (Simplest next)
   - Window-based counting
   - Window reset logic
   - Database state management

3. **Implement SlidingWindowAlgorithm** (More complex)
   - Time-based sliding window
   - Request timestamp tracking
   - Efficient counting within window

4. **Implement LeakyBucketAlgorithm** (Last)
   - Queue-based logic
   - Constant leak rate
   - Capacity management

### Phase 4: Service Layer (Priority: HIGH)
**Goal**: Implement business logic that orchestrates rate limiting

1. **RateLimitConfigService**
   - Implement configuration retrieval with caching
   - Implement create/update/delete operations
   - Add cache invalidation logic
   - Handle default configurations
   - Add error handling

2. **RateLimitChecker**
   - Implement core rate limit checking logic
   - Integrate with algorithms
   - Handle database transactions
   - Implement atomic operations (SELECT FOR UPDATE)
   - Calculate remaining requests and reset times
   - Handle record creation/updates

3. **RateLimiterService**
   - Implement main orchestration logic
   - Coordinate between ConfigService and Checker
   - Build RateLimitResponse objects
   - Handle errors and exceptions
   - Add logging

### Phase 5: API Layer (Priority: MEDIUM)
**Goal**: Expose REST endpoints

1. **RateLimiterController**
   - Implement POST /api/v1/rate-limit/check endpoint
   - Add request validation
   - Implement GET /api/v1/rate-limit/config/{clientId}
   - Implement PUT /api/v1/rate-limit/config/{clientId}
   - Add proper HTTP status codes
   - Add API documentation annotations (Swagger)

2. **HealthController** (Optional - Actuator may be sufficient)
   - Custom health checks if needed
   - Database health check

### Phase 6: Testing (Priority: HIGH)
**Goal**: Ensure reliability and correctness

1. **Unit Tests**
   - Algorithm tests (each algorithm)
   - Service layer tests (with mocks)
   - Utility function tests
   - Repository tests

2. **Integration Tests**
   - Set up Testcontainers for PostgreSQL
   - Test full request flow
   - Test concurrent requests
   - Test distributed scenarios
   - Test configuration management

3. **API Tests**
   - Test all endpoints
   - Test error scenarios
   - Test validation

### Phase 7: Enhancements & Polish (Priority: MEDIUM)
**Goal**: Production-ready features

1. **Metrics & Monitoring**
   - Add custom metrics (Micrometer)
   - Track request rates, rejection rates
   - Track algorithm usage
   - Add performance metrics

2. **Logging**
   - Add structured logging
   - Add correlation IDs
   - Configure log levels appropriately

3. **Documentation**
   - Add JavaDoc comments
   - Update README with usage examples
   - Add API documentation (Swagger UI)

### Phase 8: Deployment Preparation (Priority: LOW - Can be done in parallel)
**Goal**: Ready for production deployment

1. **Docker**
   - Test Docker build
   - Test docker-compose setup
   - Verify health checks

2. **Kubernetes**
   - Test deployment manifests
   - Verify ConfigMap and Secrets
   - Test scaling

3. **CI/CD**
   - Configure GitHub Actions
   - Test build pipeline
   - Set up automated testing

## Recommended Implementation Timeline

### Week 1: Foundation
1. Database setup and testing
2. Enhance model classes
3. Repository implementation
4. Configuration classes
5. Utility classes (KeyGenerator, AlgorithmFactory)

### Week 2: Core Algorithms
1. TokenBucketAlgorithm (fully implement and test)
2. FixedWindowAlgorithm
3. Unit tests for algorithms

### Week 3: Service Layer
1. RateLimitConfigService
2. RateLimitChecker
3. RateLimiterService
4. Integration tests

### Week 4: API & Testing
1. RateLimiterController
2. API tests
3. End-to-end tests
4. Performance testing

### Week 5: Remaining Algorithms & Polish
1. SlidingWindowAlgorithm
2. LeakyBucketAlgorithm
3. Metrics and monitoring
4. Documentation

### Week 6: Deployment
1. Docker testing
2. Kubernetes deployment
3. CI/CD setup
4. Production readiness

## Quick Start Recommendation

**If you want to see results quickly**, follow this minimal path:

1. **Day 1**: Database setup + Model enhancements + Repository methods
2. **Day 2**: AlgorithmFactory + RateLimitKeyGenerator + TokenBucketAlgorithm (basic)
3. **Day 3**: RateLimitConfigService + RateLimitChecker (basic)
4. **Day 4**: RateLimiterService + RateLimiterController
5. **Day 5**: Test the full flow end-to-end

This gives you a working rate limiter with one algorithm in ~5 days, then you can iterate and add more features.

## Key Files to Implement First

1. `RateLimitConfigRepository.java` - Add findByClientId method
2. `RateLimitRepository.java` - Add findByClientIdAndKey with locking
3. `AlgorithmFactory.java` - Complete implementation
4. `TokenBucketAlgorithm.java` - Full algorithm logic
5. `RateLimitConfigService.java` - With caching
6. `RateLimitChecker.java` - Core checking logic
7. `RateLimiterService.java` - Orchestration
8. `RateLimiterController.java` - REST endpoints

## Implementation Details

### Algorithm Selection Strategy
- Factory pattern for algorithm instantiation
- Configuration-driven algorithm selection per client
- Default algorithm fallback

### Distributed Rate Limiting
- Use PostgreSQL as shared state store
- Atomic operations (SELECT FOR UPDATE) for consistency
- Consider Redis for high-performance scenarios (optional enhancement)

### Performance Optimizations
- Connection pooling
- Prepared statements
- Batch operations where applicable
- Caching of configurations (Caffeine cache)
- Async processing for non-critical operations

## Testing Strategy

### Unit Tests
- Algorithm logic testing (each algorithm)
- Service layer mocking
- Utility functions

### Integration Tests
- Testcontainers for PostgreSQL
- API endpoint testing
- Database transaction testing

### Load Tests
- JMeter or Gatling scripts
- Test concurrent requests
- Verify distributed behavior

## Configuration

### application.yml Structure
```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/ratelimiter
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
  
ratelimiter:
  default-algorithm: TOKEN_BUCKET
  cache:
    config-ttl-seconds: 300
  metrics:
    enabled: true
```

## Deployment

### Docker
- Multi-stage build for optimized image size
- Health check configuration
- Environment variable injection

### Kubernetes
- Deployment with resource limits
- Service for internal/external access
- ConfigMap for configuration
- Secrets for sensitive data
- Horizontal Pod Autoscaler (HPA)
- Ingress for external access

### Production Considerations
- Database connection pooling tuning
- JVM memory settings
- Graceful shutdown
- Circuit breaker pattern (Resilience4j)
- Distributed tracing (optional: Zipkin/Jaeger)

## Monitoring & Observability

- **Metrics**: Request rate, rejection rate, latency, algorithm distribution
- **Logging**: Structured logging with correlation IDs
- **Health Checks**: Database connectivity, algorithm health
- **Alerting**: High rejection rates, database connection failures

## CI/CD Pipeline

1. Build and test
2. Run integration tests
3. Build Docker image
4. Push to container registry
5. Deploy to staging
6. Run smoke tests
7. Deploy to production (manual approval)

## Additional Tools & Frameworks

- **Flyway**: Database migration management
- **Lombok**: Reduce boilerplate code
- **MapStruct**: DTO mapping (if needed)
- **Resilience4j**: Circuit breaker, retry mechanisms
- **Micrometer**: Metrics collection
- **Spring Boot Actuator**: Health and metrics endpoints

