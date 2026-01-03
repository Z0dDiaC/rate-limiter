# Rate Limiter Microservice

A production-ready rate limiter microservice built with Spring Boot and PostgreSQL, supporting multiple rate limiting algorithms.

## Features

- Multiple rate limiting algorithms (Token Bucket, Sliding Window, Fixed Window, Leaky Bucket)
- Distributed rate limiting using PostgreSQL
- RESTful API for rate limit checking
- Configuration management per client
- Health checks and metrics (Prometheus)
- Docker and Kubernetes deployment ready

## Technology Stack

- Java 17+
- Spring Boot 3.x
- PostgreSQL 15+
- Gradle
- Docker
- Kubernetes

## Getting Started

### Prerequisites

- Java 17 or higher
- PostgreSQL 15+
- Gradle 7.x or higher

### Running Locally

1. Start PostgreSQL:
```bash
docker-compose -f docker/docker-compose.yml up -d postgres
```

2. Run the application:
```bash
./gradlew bootRun
```

### Building

```bash
./gradlew build
```

### Running Tests

```bash
./gradlew test
./gradlew integrationTest
```

## API Endpoints

- `POST /api/v1/rate-limit/check` - Check if request is allowed
- `GET /api/v1/rate-limit/config/{clientId}` - Get configuration
- `PUT /api/v1/rate-limit/config/{clientId}` - Update configuration
- `GET /actuator/health` - Health check
- `GET /actuator/metrics` - Prometheus metrics

## Deployment

See the `docker/`, `k8s/`, and `helm/` directories for deployment configurations.

## License

MIT

