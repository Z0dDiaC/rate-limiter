# Rate Limiter Microservice - Architecture & Component Documentation

## Table of Contents
1. [System Overview](#system-overview)
2. [Architecture Diagram](#architecture-diagram)
3. [Component Overview](#component-overview)
4. [Detailed Component Documentation](#detailed-component-documentation)
5. [Data Flow](#data-flow)
6. [Database Schema](#database-schema)
7. [Rate Limiting Algorithms](#rate-limiting-algorithms)
8. [API Design](#api-design)
9. [Configuration Management](#configuration-management)
10. [Deployment Architecture](#deployment-architecture)
11. [Development Workflow](#development-workflow)

---

## System Overview

The Rate Limiter Microservice is a standalone, production-ready service that provides distributed rate limiting capabilities. It acts as a centralized rate limiting service that other microservices can call via HTTP to check if a request should be allowed based on configurable rate limiting rules.

### Key Features
- **Multiple Algorithm Support**: Token Bucket, Sliding Window, Fixed Window, and Leaky Bucket
- **Distributed Rate Limiting**: Uses PostgreSQL as a shared state store for multi-instance deployments
- **Per-Client Configuration**: Each client/service can have its own rate limiting configuration
- **Production Ready**: Includes monitoring, health checks, metrics, and comprehensive error handling
- **Scalable**: Designed to handle high-throughput scenarios with connection pooling and caching

### Technology Stack
- **Framework**: Spring Boot 3.x (Java 17+)
- **Database**: PostgreSQL 15+
- **Build Tool**: Gradle
- **Containerization**: Docker
- **Orchestration**: Kubernetes with Helm charts
- **Monitoring**: Spring Boot Actuator, Micrometer, Prometheus

---

## Architecture Diagram

```
┌─────────────────┐
│  Client Service │
│  (HTTP Request) │
└────────┬────────┘
         │
         │ POST /api/v1/rate-limit/check
         │ {clientId, identifier, algorithm}
         │
         ▼
┌─────────────────────────────────────┐
│     Rate Limiter Microservice        │
│  ┌────────────────────────────────┐  │
│  │   RateLimiterController        │  │
│  │   (REST API Layer)              │  │
│  └────────────┬───────────────────┘  │
│               │                       │
│  ┌────────────▼───────────────────┐  │
│  │   RateLimiterService           │  │
│  │   (Orchestration Layer)        │  │
│  └────────────┬───────────────────┘  │
│               │                       │
│  ┌────────────▼───────────────────┐  │
│  │   RateLimitChecker            │  │
│  │   (Business Logic)             │  │
│  └────────────┬───────────────────┘  │
│               │                       │
│  ┌────────────▼───────────────────┐  │
│  │   AlgorithmFactory             │  │
│  │   (Algorithm Selection)         │  │
│  └────────────┬───────────────────┘  │
│               │                       │
│  ┌────────────▼───────────────────┐  │
│  │   RateLimitAlgorithm          │  │
│  │   (TokenBucket/Sliding/etc)   │  │
│  └────────────┬───────────────────┘  │
│               │                       │
│  ┌────────────▼───────────────────┐  │
│  │   Repository Layer             │  │
│  │   (JPA/Hibernate)              │  │
│  └────────────┬───────────────────┘  │
└───────────────┼───────────────────────┘
                │
                │ JDBC
                │
                ▼
        ┌───────────────┐
        │  PostgreSQL   │
        │  Database     │
        └───────────────┘
```

---

## Component Overview

The system follows a layered architecture pattern with clear separation of concerns:

### Layer 1: Presentation Layer (Controllers)
- **RateLimiterController**: Main REST API endpoints for rate limit checking
- **HealthController**: Health check and monitoring endpoints

### Layer 2: Service Layer
- **RateLimiterService**: Main orchestration service that coordinates the rate limiting flow
- **RateLimitChecker**: Core business logic for executing rate limit checks
- **RateLimitConfigService**: Manages rate limit configurations per client

### Layer 3: Algorithm Layer
- **RateLimitAlgorithm**: Interface defining the contract for all algorithms
- **TokenBucketAlgorithm**: Token bucket implementation
- **SlidingWindowAlgorithm**: Sliding window implementation
- **FixedWindowAlgorithm**: Fixed window implementation
- **LeakyBucketAlgorithm**: Leaky bucket implementation

### Layer 4: Data Access Layer
- **RateLimitRepository**: Repository for rate limit records
- **RateLimitConfigRepository**: Repository for rate limit configurations

### Layer 5: Model Layer
- **RateLimitRequest**: Request DTO for rate limit checks
- **RateLimitResponse**: Response DTO with allow/deny status
- **RateLimitConfig**: Entity for client rate limit configurations
- **RateLimitRecord**: Entity for tracking rate limit state

### Layer 6: Utility Layer
- **AlgorithmFactory**: Factory pattern for algorithm instantiation
- **RateLimitKeyGenerator**: Utility for generating unique rate limit keys

### Layer 7: Configuration Layer
- **RateLimiterConfig**: Application-level rate limiter configuration
- **DatabaseConfig**: Database connection and JPA configuration
- **WebConfig**: Web layer configuration (CORS, interceptors, etc.)

### Layer 8: Exception Handling
- **RateLimitException**: Custom exception for rate limiting errors
- **GlobalExceptionHandler**: Centralized exception handling

---

## Detailed Component Documentation

### 1. Controllers

#### RateLimiterController
**Purpose**: Exposes REST API endpoints for rate limiting operations.

**Responsibilities**:
- Accept HTTP requests for rate limit checks
- Validate incoming requests
- Delegate to service layer
- Return appropriate HTTP responses

**Key Endpoints**:
- `POST /api/v1/rate-limit/check`: Check if a request is allowed
- `GET /api/v1/rate-limit/config/{clientId}`: Retrieve client configuration
- `PUT /api/v1/rate-limit/config/{clientId}`: Update client configuration

**Request Flow**:
1. Receives HTTP request
2. Validates request body/parameters
3. Calls `RateLimiterService.checkRateLimit()`
4. Returns `RateLimitResponse` with allow/deny status

#### HealthController
**Purpose**: Provides health check endpoints for monitoring and orchestration.

**Endpoints**:
- `GET /actuator/health`: Spring Boot Actuator health endpoint
- Custom health checks for database connectivity

---

### 2. Service Layer

#### RateLimiterService
**Purpose**: Main orchestration service that coordinates the entire rate limiting flow.

**Responsibilities**:
- Entry point for rate limit checking logic
- Coordinates between configuration service and checker
- Handles caching of configurations
- Manages transaction boundaries
- Provides high-level business logic

**Key Methods**:
- `checkRateLimit(RateLimitRequest request)`: Main method for checking rate limits
- Orchestrates the flow: Get config → Generate key → Check limit → Return response

**Dependencies**:
- `RateLimitConfigService`: For retrieving/updating configurations
- `RateLimitChecker`: For executing the actual rate limit check
- `AlgorithmFactory`: For algorithm selection

#### RateLimitChecker
**Purpose**: Core business logic for executing rate limit checks using the selected algorithm.

**Responsibilities**:
- Execute the rate limiting algorithm
- Interact with database for state management
- Handle atomic operations for distributed rate limiting
- Calculate remaining requests and reset times
- Update rate limit records in database

**Key Methods**:
- `checkLimit(String key, RateLimitConfig config)`: Execute rate limit check
- Uses `SELECT FOR UPDATE` for atomic operations in distributed scenarios
- Updates or creates rate limit records

**Database Operations**:
- Atomic read-modify-write operations
- Optimistic locking for concurrent updates
- Transaction management

#### RateLimitConfigService
**Purpose**: Manages rate limit configurations for different clients.

**Responsibilities**:
- Retrieve client-specific configurations
- Create/update/delete configurations
- Cache configurations for performance
- Provide default configurations when client config doesn't exist

**Key Methods**:
- `getConfig(String clientId)`: Retrieve configuration (with caching)
- `createOrUpdateConfig(String clientId, RateLimitConfig config)`: Save configuration
- `getDefaultConfig()`: Return default configuration

**Caching Strategy**:
- Uses Caffeine cache with TTL (default: 300 seconds)
- Cache key: `clientId`
- Cache invalidation on updates

---

### 3. Algorithm Layer

#### RateLimitAlgorithm Interface
**Purpose**: Defines the contract that all rate limiting algorithms must implement.

**Interface Methods**:
```java
boolean isAllowed(String key, RateLimitConfig config);
void reset(String key);
```

**Key Design**:
- Strategy pattern implementation
- Allows runtime algorithm selection
- Each algorithm is stateless (state stored in database)

#### TokenBucketAlgorithm
**Purpose**: Implements token bucket rate limiting algorithm.

**How It Works**:
1. Maintains a bucket with tokens
2. Each request consumes one token
3. Tokens are refilled at a constant rate (refillRate per second)
4. Allows burst traffic up to bucket capacity
5. Smooth rate limiting with burst capability

**Configuration Parameters**:
- `maxRequests`: Maximum bucket capacity (burst size)
- `refillRate`: Tokens added per second
- `timeWindowSeconds`: Not used (continuous refill)

**Use Cases**: API rate limiting where burst traffic is acceptable

#### SlidingWindowAlgorithm
**Purpose**: Implements sliding window rate limiting algorithm.

**How It Works**:
1. Maintains a time-based window that slides forward
2. Tracks request timestamps within the window
3. Counts requests in the current window
4. Rejects requests when count exceeds limit
5. More accurate than fixed window but higher memory usage

**Configuration Parameters**:
- `maxRequests`: Maximum requests allowed in window
- `timeWindowSeconds`: Size of the sliding window

**Use Cases**: When precise rate limiting is required

#### FixedWindowAlgorithm
**Purpose**: Implements fixed window (time bucket) rate limiting algorithm.

**How It Works**:
1. Divides time into fixed windows (e.g., per minute)
2. Counts requests in the current window
3. Resets count at window boundary
4. Simple and memory efficient
5. Can allow bursts at window boundaries

**Configuration Parameters**:
- `maxRequests`: Maximum requests per window
- `timeWindowSeconds`: Window size (e.g., 60 for per-minute)

**Use Cases**: Simple rate limiting with acceptable boundary bursts

#### LeakyBucketAlgorithm
**Purpose**: Implements leaky bucket rate limiting algorithm.

**How It Works**:
1. Maintains a queue/bucket with fixed capacity
2. Requests are added to the bucket
3. Requests leak out at a constant rate
4. Rejects requests when bucket is full
5. Ensures constant output rate

**Configuration Parameters**:
- `maxRequests`: Bucket capacity
- `refillRate`: Leak rate (requests per second)

**Use Cases**: When constant output rate is required

---

### 4. Data Access Layer

#### RateLimitRepository
**Purpose**: JPA repository for rate limit records.

**Entity**: `RateLimitRecord`

**Key Operations**:
- Find by clientId and key
- Save/update records
- Atomic updates with `@Lock(LockModeType.PESSIMISTIC_WRITE)`

**Custom Queries**:
- `findByClientIdAndKey(String clientId, String key)`: Find specific record
- Cleanup queries for old records (optional)

#### RateLimitConfigRepository
**Purpose**: JPA repository for rate limit configurations.

**Entity**: `RateLimitConfig`

**Key Operations**:
- Find by clientId
- Save/update configurations
- Default configuration retrieval

**Custom Queries**:
- `findByClientId(String clientId)`: Find client configuration

---

### 5. Model Layer

#### RateLimitRequest
**Purpose**: DTO for incoming rate limit check requests.

**Fields**:
- `clientId` (String): Identifier for the client/service making the request
- `identifier` (String): Unique identifier for the entity being rate limited (e.g., user ID, IP address)
- `algorithm` (String, optional): Algorithm to use (defaults to client's configured algorithm)

#### RateLimitResponse
**Purpose**: DTO for rate limit check responses.

**Fields**:
- `allowed` (boolean): Whether the request is allowed
- `remainingRequests` (int): Number of remaining requests in the current window
- `resetTime` (Instant): When the rate limit will reset

#### RateLimitConfig (Entity)
**Purpose**: Entity representing a client's rate limiting configuration.

**Database Table**: `rate_limit_config`

**Fields**:
- `id`: Primary key
- `clientId`: Unique client identifier
- `algorithmType`: Algorithm to use (TOKEN_BUCKET, SLIDING_WINDOW, etc.)
- `maxRequests`: Maximum requests allowed
- `timeWindowSeconds`: Time window size
- `burstCapacity`: For token bucket (optional)
- `refillRate`: For token bucket/leaky bucket (optional)
- `createdAt`, `updatedAt`: Timestamps

#### RateLimitRecord (Entity)
**Purpose**: Entity tracking the current state of rate limiting for a specific key.

**Database Table**: `rate_limit_record`

**Fields**:
- `id`: Primary key
- `clientId`: Client identifier
- `key`: Composite key (clientId:identifier)
- `algorithmType`: Algorithm being used
- `currentCount`: Current request count (for window-based algorithms)
- `windowStart`: Start time of current window
- `tokens`: Current token count (for token bucket)
- `lastRefill`: Last token refill time
- `updatedAt`: Last update timestamp

**Unique Constraint**: `(clientId, key)` ensures one record per rate limit key

---

### 6. Utility Layer

#### AlgorithmFactory
**Purpose**: Factory for creating algorithm instances using the Strategy pattern.

**Responsibilities**:
- Map algorithm type strings to algorithm implementations
- Provide singleton algorithm instances
- Handle unknown algorithm types (fallback to default)

**Algorithm Mapping**:
- `TOKEN_BUCKET` → `TokenBucketAlgorithm`
- `SLIDING_WINDOW` → `SlidingWindowAlgorithm`
- `FIXED_WINDOW` → `FixedWindowAlgorithm`
- `LEAKY_BUCKET` → `LeakyBucketAlgorithm`

#### RateLimitKeyGenerator
**Purpose**: Utility for generating consistent rate limit keys.

**Key Format**: `{clientId}:{identifier}`

**Example**: `service-a:user-123`

**Why Important**: Ensures consistent key generation across the system for proper rate limiting

---

### 7. Configuration Layer

#### RateLimiterConfig
**Purpose**: Spring configuration class for rate limiter-specific settings.

**Responsibilities**:
- Bean definitions for rate limiter components
- Cache configuration (Caffeine)
- Default algorithm configuration
- Metrics configuration

#### DatabaseConfig
**Purpose**: Database and JPA configuration.

**Responsibilities**:
- Connection pool configuration (HikariCP)
- JPA/Hibernate settings
- Transaction management
- Database health checks

#### WebConfig
**Purpose**: Web layer configuration.

**Responsibilities**:
- CORS configuration
- Interceptors
- Request/response logging
- API versioning

---

### 8. Exception Handling

#### RateLimitException
**Purpose**: Custom exception for rate limiting errors.

**Use Cases**:
- Configuration not found
- Invalid algorithm type
- Database errors during rate limit check

#### GlobalExceptionHandler
**Purpose**: Centralized exception handling using `@ControllerAdvice`.

**Responsibilities**:
- Catch and handle all exceptions
- Return appropriate HTTP status codes
- Log errors appropriately
- Provide user-friendly error messages

**Exception Mapping**:
- `RateLimitException` → 400 Bad Request or 429 Too Many Requests
- `EntityNotFoundException` → 404 Not Found
- `Exception` → 500 Internal Server Error

---

## Data Flow

### Rate Limit Check Flow

```
1. Client Service
   └─> POST /api/v1/rate-limit/check
       {clientId: "service-a", identifier: "user-123"}

2. RateLimiterController
   └─> Validates request
   └─> Calls RateLimiterService.checkRateLimit()

3. RateLimiterService
   └─> Gets configuration (RateLimitConfigService)
       ├─> Check cache first
       ├─> If not cached, query database
       └─> Cache result
   └─> Generates key (RateLimitKeyGenerator)
       └─> "service-a:user-123"
   └─> Calls RateLimitChecker.checkLimit()

4. RateLimitChecker
   └─> Gets algorithm (AlgorithmFactory)
       └─> Based on config.algorithmType
   └─> Database transaction starts
   └─> SELECT FOR UPDATE rate_limit_record
       └─> Lock row for atomic update
   └─> Algorithm.isAllowed(key, config)
       └─> Algorithm-specific logic
       └─> Updates record state
   └─> Saves/updates rate_limit_record
   └─> Transaction commits
   └─> Returns result

5. RateLimiterService
   └─> Builds RateLimitResponse
       ├─> allowed: true/false
       ├─> remainingRequests: X
       └─> resetTime: timestamp

6. RateLimiterController
   └─> Returns HTTP 200 OK
       └─> RateLimitResponse JSON
```

### Configuration Update Flow

```
1. PUT /api/v1/rate-limit/config/{clientId}
   └─> RateLimiterController
       └─> RateLimitConfigService.createOrUpdateConfig()
           ├─> Save to database
           ├─> Invalidate cache
           └─> Return updated config
```

---

## Database Schema

### rate_limit_config Table

Stores rate limiting configurations for each client.

| Column | Type | Description |
|--------|------|-------------|
| id | BIGSERIAL | Primary key |
| client_id | VARCHAR(255) | Unique client identifier |
| algorithm_type | VARCHAR(50) | Algorithm type (TOKEN_BUCKET, etc.) |
| max_requests | INTEGER | Maximum requests allowed |
| time_window_seconds | INTEGER | Time window size in seconds |
| burst_capacity | INTEGER | Token bucket capacity (nullable) |
| refill_rate | DOUBLE | Tokens per second (nullable) |
| created_at | TIMESTAMP | Creation timestamp |
| updated_at | TIMESTAMP | Last update timestamp |

**Indexes**:
- Primary key on `id`
- Unique constraint on `client_id`
- Index on `client_id` for faster lookups

### rate_limit_record Table

Stores the current state of rate limiting for each unique key.

| Column | Type | Description |
|--------|------|-------------|
| id | BIGSERIAL | Primary key |
| client_id | VARCHAR(255) | Client identifier |
| key | VARCHAR(500) | Composite key (clientId:identifier) |
| algorithm_type | VARCHAR(50) | Algorithm being used |
| current_count | INTEGER | Current request count |
| window_start | TIMESTAMP | Window start time |
| tokens | DOUBLE | Current token count (for token bucket) |
| last_refill | TIMESTAMP | Last token refill time |
| updated_at | TIMESTAMP | Last update timestamp |

**Indexes**:
- Primary key on `id`
- Unique constraint on `(client_id, key)`
- Index on `client_id` for faster lookups
- Index on `key` for faster lookups
- Index on `updated_at` for cleanup operations

**Concurrency Handling**:
- Uses `SELECT FOR UPDATE` for pessimistic locking
- Ensures atomic read-modify-write operations
- Prevents race conditions in distributed deployments

---

## Rate Limiting Algorithms

### Algorithm Comparison

| Algorithm | Accuracy | Memory | Burst Handling | Use Case |
|-----------|----------|--------|----------------|----------|
| Token Bucket | Medium | Low | Excellent | APIs with burst tolerance |
| Sliding Window | High | High | Good | Precise rate limiting |
| Fixed Window | Low | Low | Poor (boundary bursts) | Simple scenarios |
| Leaky Bucket | Medium | Low | Good | Constant output rate |

### Algorithm Selection Guidelines

1. **Token Bucket**: Use when burst traffic is acceptable and you want smooth rate limiting
2. **Sliding Window**: Use when precise rate limiting is critical
3. **Fixed Window**: Use for simple scenarios with acceptable boundary bursts
4. **Leaky Bucket**: Use when constant output rate is required

---

## API Design

### Rate Limit Check Endpoint

**Endpoint**: `POST /api/v1/rate-limit/check`

**Request Body**:
```json
{
  "clientId": "service-a",
  "identifier": "user-123",
  "algorithm": "TOKEN_BUCKET"  // Optional, uses client's default if not provided
}
```

**Response (200 OK)**:
```json
{
  "allowed": true,
  "remainingRequests": 99,
  "resetTime": "2024-01-01T12:00:00Z"
}
```

**Response (429 Too Many Requests)**:
```json
{
  "allowed": false,
  "remainingRequests": 0,
  "resetTime": "2024-01-01T12:01:00Z",
  "message": "Rate limit exceeded"
}
```

### Configuration Endpoints

**Get Configuration**: `GET /api/v1/rate-limit/config/{clientId}`

**Update Configuration**: `PUT /api/v1/rate-limit/config/{clientId}`

**Request Body**:
```json
{
  "algorithmType": "TOKEN_BUCKET",
  "maxRequests": 100,
  "timeWindowSeconds": 60,
  "burstCapacity": 150,
  "refillRate": 2.0
}
```

### Health Check Endpoint

**Endpoint**: `GET /actuator/health`

**Response**:
```json
{
  "status": "UP",
  "components": {
    "db": {
      "status": "UP"
    }
  }
}
```

### Metrics Endpoint

**Endpoint**: `GET /actuator/metrics`

Provides Prometheus-compatible metrics:
- Request rate
- Rejection rate
- Latency percentiles
- Algorithm distribution
- Database connection pool metrics

---

## Configuration Management

### Application Configuration (application.yml)

**Database Configuration**:
- Connection URL, username, password
- Connection pool settings (HikariCP)
- JPA/Hibernate settings

**Rate Limiter Configuration**:
- Default algorithm
- Cache TTL
- Metrics enabled/disabled

**Server Configuration**:
- Port
- Actuator endpoints

### Environment-Specific Configuration

- **application-dev.yml**: Development settings (debug logging, local database)
- **application-prod.yml**: Production settings (externalized secrets, optimized pool sizes)
- **application-test.yml**: Test settings (test database, in-memory options)

### Configuration Priority

1. Environment variables (highest priority)
2. application-{profile}.yml
3. application.yml (lowest priority)

---

## Deployment Architecture

### Docker Deployment

**Multi-stage Build**:
1. Build stage: Compile application
2. Runtime stage: Minimal JRE image with application JAR

**Docker Compose**:
- PostgreSQL service
- Rate Limiter service
- Health checks
- Volume persistence

### Kubernetes Deployment

**Components**:
- **Deployment**: Application pods with replicas
- **Service**: ClusterIP for internal access
- **ConfigMap**: Application configuration
- **Secret**: Database credentials
- **Ingress**: External access (optional)

**Scaling**:
- Horizontal Pod Autoscaler (HPA)
- Based on CPU/memory metrics
- Min/Max replicas configuration

### Helm Charts

**Chart Structure**:
- `Chart.yaml`: Chart metadata
- `values.yaml`: Default configuration values
- `templates/`: Kubernetes manifest templates

**Customization**:
- Replica count
- Resource limits
- Database configuration
- Algorithm defaults

---

## Development Workflow

### Local Development Setup

1. **Prerequisites**:
   - Java 17+
   - PostgreSQL 15+
   - Gradle 7.x+

2. **Start Database**:
   ```bash
   docker-compose -f docker/docker-compose.yml up -d postgres
   ```

3. **Run Application**:
   ```bash
   ./gradlew bootRun
   ```

4. **Run Tests**:
   ```bash
   ./gradlew test
   ./gradlew integrationTest
   ```

### Code Organization

- **Package Structure**: Follows domain-driven design
- **Naming Conventions**: 
  - Controllers: `*Controller`
  - Services: `*Service`
  - Repositories: `*Repository`
  - Models: Domain names (e.g., `RateLimitConfig`)

### Testing Strategy

1. **Unit Tests**: Test individual components in isolation
2. **Integration Tests**: Test with real database (Testcontainers)
3. **API Tests**: Test REST endpoints
4. **Load Tests**: JMeter/Gatling for performance testing

### Adding a New Algorithm

1. Implement `RateLimitAlgorithm` interface
2. Add algorithm type to enum/constants
3. Register in `AlgorithmFactory`
4. Add unit tests
5. Update documentation

---

## Key Design Decisions

### Why PostgreSQL for Distributed Rate Limiting?

- **ACID Compliance**: Ensures data consistency
- **Pessimistic Locking**: `SELECT FOR UPDATE` prevents race conditions
- **Mature Ecosystem**: Well-supported, reliable
- **Flexibility**: Can add Redis later for high-performance scenarios

### Why Multiple Algorithms?

- **Different Use Cases**: Each algorithm has strengths for different scenarios
- **Flexibility**: Clients can choose the best algorithm for their needs
- **Future-Proof**: Easy to add new algorithms

### Why Caching?

- **Performance**: Reduces database queries for configurations
- **Scalability**: Improves throughput
- **TTL-based**: Balances freshness and performance

### Why Factory Pattern for Algorithms?

- **Extensibility**: Easy to add new algorithms
- **Testability**: Easy to mock and test
- **Separation of Concerns**: Algorithm selection logic isolated

---

## Performance Considerations

### Database Optimization

- **Connection Pooling**: HikariCP with tuned pool sizes
- **Indexes**: Strategic indexes on frequently queried columns
- **Prepared Statements**: Automatic with JPA
- **Batch Operations**: For bulk updates (if needed)

### Caching Strategy

- **Configuration Cache**: Caffeine cache with TTL
- **Cache Invalidation**: On configuration updates
- **Cache Size**: Configurable, default unlimited

### Concurrency Handling

- **Pessimistic Locking**: `SELECT FOR UPDATE` for atomic operations
- **Transaction Isolation**: READ_COMMITTED (default)
- **Connection Pool**: Sized for expected concurrent requests

---

## Monitoring & Observability

### Metrics

- **Request Rate**: Requests per second
- **Rejection Rate**: Rate limit violations
- **Latency**: P50, P95, P99 percentiles
- **Algorithm Distribution**: Which algorithms are used
- **Database Metrics**: Connection pool, query performance

### Health Checks

- **Application Health**: Spring Boot Actuator
- **Database Health**: Connection test
- **Readiness Probe**: Checks if service can accept traffic
- **Liveness Probe**: Checks if service is running

### Logging

- **Structured Logging**: JSON format in production
- **Log Levels**: Configurable per environment
- **Correlation IDs**: For request tracing
- **Sensitive Data**: Never logged

---

## Security Considerations

### Input Validation

- **Request Validation**: Validate all inputs
- **SQL Injection**: Prevented by JPA parameterized queries
- **XSS**: Not applicable (API-only service)

### Secrets Management

- **Database Credentials**: Stored in Kubernetes secrets
- **Environment Variables**: Never committed to code
- **Secret Rotation**: Support for dynamic secret updates

### Rate Limiting on Rate Limiter

- **Self-Protection**: Consider rate limiting the rate limiter itself
- **Circuit Breaker**: Resilience4j for downstream protection

---

## Troubleshooting Guide

### Common Issues

1. **High Database Connections**
   - Check connection pool configuration
   - Monitor connection pool metrics
   - Consider connection pool size tuning

2. **Rate Limits Not Working**
   - Check configuration exists for client
   - Verify algorithm implementation
   - Check database connectivity

3. **Performance Issues**
   - Check database indexes
   - Monitor query performance
   - Review cache hit rates
   - Check connection pool utilization

4. **Distributed Rate Limiting Issues**
   - Verify database connectivity from all instances
   - Check transaction isolation levels
   - Monitor lock contention

---

## Future Enhancements

### Potential Improvements

1. **Redis Integration**: For high-performance scenarios
2. **Rate Limit Rules Engine**: More complex rule definitions
3. **Rate Limit Analytics**: Historical analysis and reporting
4. **Webhook Support**: Notifications on rate limit violations
5. **Multi-Tenancy**: Enhanced isolation between clients
6. **Rate Limit Templates**: Predefined configurations

---

## Additional Resources

- [Spring Boot Documentation](https://spring.io/projects/spring-boot)
- [PostgreSQL Documentation](https://www.postgresql.org/docs/)
- [Rate Limiting Algorithms Explained](https://en.wikipedia.org/wiki/Rate_limiting)
- [Kubernetes Documentation](https://kubernetes.io/docs/)

---

**Last Updated**: 2024-01-01
**Version**: 1.0.0
**Maintainer**: Development Team

