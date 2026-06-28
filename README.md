# Spring Boot 4 WebFlux Boilerplate

Production-ready, non-blocking REST API boilerplate built on Spring Boot 4, Spring WebFlux, and Spring Security 7.

---

## Stack

| Concern | Technology |
|---|---|
| Runtime | Java 21, Spring Boot 4 (WebFlux / Project Reactor) |
| Security | Spring Security 7 — stateless JWT (JJWT 0.12) |
| Data | Spring Data R2DBC + PostgreSQL (reactive) |
| Migrations | Flyway (JDBC side-channel alongside R2DBC) |
| Resilience | Resilience4j 2.x — circuit breaker, retry, time limiter |
| API docs | SpringDoc OpenAPI 2.x — `/swagger-ui.html` |
| Observability | Micrometer Tracing (OTel bridge), Prometheus, ECS structured logs |
| Testing | JUnit 5, WebTestClient, Testcontainers, reactor-test |
| Coverage gate | JaCoCo — 70 % line coverage enforced at `verify` phase |

---

## Project structure

```
src/main/java/com/example/boilerplate/
├── BoilerplateApplication.java          # Entry point; excludes JDBC auto-config
├── common/
│   ├── api/
│   │   ├── ApiResponse.java             # Success envelope  (data + correlationId + timestamp)
│   │   └── PageResponse.java            # Paginated wrapper around Spring's Page<T>
│   ├── exception/
│   │   └── AppException.java            # Sealed hierarchy: 404 / 409 / 400 / 401 / 403
│   └── filter/
│       ├── CorrelationIdFilter.java      # X-Correlation-ID propagation via Reactor Context
│       └── IdempotencyFilter.java        # POST idempotency via DB unique constraint
├── config/
│   ├── FlywayConfig.java                # Manual Flyway bean (JDBC, no DataSource bean)
│   ├── OpenApiConfig.java               # SpringDoc + JWT security scheme
│   ├── R2dbcConfig.java                 # @EnableR2dbcAuditing + repositories
│   ├── ResilienceConfig.java            # CircuitBreaker / Retry / TimeLimiter registries
│   ├── SecurityConfig.java             # SecurityWebFilterChain, CORS, 401/403 handlers
│   └── WebClientConfig.java            # Shared WebClient with pool limits + timeouts
├── domain/user/
│   ├── User.java                        # @Table entity — @Version (optimistic locking)
│   ├── UserRepository.java              # ReactiveCrudRepository + pagination
│   ├── UserService.java                 # Business logic (register / login / CRUD)
│   └── dto/                             # Records: CreateUserRequest, UpdateUserRequest,
│                                        #           LoginRequest, UserResponse, AuthResponse
├── infrastructure/
│   ├── client/
│   │   └── ExampleApiClient.java        # WebClient + Resilience4j usage pattern
│   └── idempotency/
│       ├── IdempotencyKey.java
│       └── IdempotencyKeyRepository.java
├── security/jwt/
│   ├── JwtProperties.java               # @ConfigurationProperties(prefix = "app.jwt")
│   ├── JwtService.java                  # Token generation + validation (boundedElastic)
│   └── JwtServerAuthenticationConverter.java  # Extracts Bearer token from header
└── web/
    ├── exception/GlobalExceptionHandler.java  # RFC 9457 ProblemDetail for all errors
    └── v1/
        ├── AuthController.java          # POST /api/v1/auth/register|login
        └── UserController.java          # GET|PUT|DELETE /api/v1/users[/{id}]
```

---

## Key design decisions

### Error shape
- **Errors** → RFC 9457 `ProblemDetail` (`application/problem+json`) — standard, plays well with HTTP tooling and API gateways.
- **Success** → `ApiResponse<T>` envelope (`data`, `correlationId`, `timestamp`) — consistent shape for front-end consumers.

### Security
- Stateless JWT; no sessions, no CSRF.
- `SecurityWebFilterChain` → `AuthenticationWebFilter` (JWT) → `@PreAuthorize` (method-level).
- 401/403 are serialised as `ProblemDetail` by inline `ServerAuthenticationEntryPoint` / `ServerAccessDeniedHandler`.
- CORS allows all origins by default — lock down `allowedOriginPatterns` in `application-prod.yml`.

### Secrets — never bake in real values
`JWT_SECRET`, `DB_PASSWORD`, etc. are env-var references in `application.yml`. In production, inject via Vault, AWS Secrets Manager, or your platform's secret injection.

### Flyway + R2DBC
`DataSourceAutoConfiguration` is excluded so no JDBC `DataSource` bean is created at runtime. `FlywayConfig` creates its own `Flyway` bean with a plain JDBC URL from `spring.flyway.*` properties.

### Idempotency
`IdempotencyFilter` inserts the `Idempotency-Key` header value into a DB table with a unique constraint *before* forwarding the request. A duplicate-key violation returns 409. To replay the original response body on retries, store the serialised response body alongside the key.

### Resilience
`ExampleApiClient` shows the canonical Resilience4j + WebFlux pattern:
```
.timeout(5s)
.transformDeferred(CircuitBreakerOperator.of(cb))
.transformDeferred(RetryOperator.of(retry))
```
Circuit breakers, retries, and time limiters are registered as Spring beans and automatically publish Micrometer metrics.

---

## Getting started

### Prerequisites
- Java 21+
- Maven 3.9+
- Docker (for Testcontainers in tests, or a local PostgreSQL for running the app)

### Run with a local PostgreSQL

```bash
# 1. Start PostgreSQL (example with Docker)
docker run -d --name pg \
  -e POSTGRES_DB=boilerplate \
  -e POSTGRES_USER=postgres \
  -e POSTGRES_PASSWORD=postgres \
  -p 5432:5432 postgres:16-alpine

# 2. Run the app (dev profile)
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

### Run with Testcontainers (no local DB needed)
```bash
./mvnw spring-boot:test-run   # uses TestBoilerplateApplication
```

### Environment variables (production)
```
DB_HOST          PostgreSQL host
DB_PORT          PostgreSQL port (default 5432)
DB_NAME          Database name
DB_USERNAME      DB user
DB_PASSWORD      DB password
JWT_SECRET       Base64-encoded ≥512-bit key (openssl rand -base64 64)
JWT_EXPIRATION_MS Token lifetime in milliseconds (default 3600000)
OTEL_EXPORTER_OTLP_ENDPOINT  OpenTelemetry collector endpoint
DOWNSTREAM_BASE_URL  Base URL for the example outbound client
```

---

## Testing

```bash
# Unit tests only (fast, no containers)
./mvnw test -pl . -Dtest="**/unit/**"

# All tests (Testcontainers spins up PostgreSQL automatically)
./mvnw verify

# Coverage report (target/site/jacoco/index.html)
./mvnw verify  # JaCoCo runs at verify phase; build fails if < 70% line coverage
```

---

## API reference

Swagger UI: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
OpenAPI JSON: [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)

### Auth endpoints (public)
| Method | Path | Description |
|---|---|---|
| `POST` | `/api/v1/auth/register` | Create account, returns `UserResponse` |
| `POST` | `/api/v1/auth/login` | Authenticate, returns JWT `AuthResponse` |

### User endpoints (JWT required)
| Method | Path | Role | Description |
|---|---|---|---|
| `GET` | `/api/v1/users` | USER, ADMIN | List users (paginated) |
| `GET` | `/api/v1/users/{id}` | USER, ADMIN | Get user by ID |
| `PUT` | `/api/v1/users/{id}` | USER, ADMIN | Update first/last name |
| `DELETE` | `/api/v1/users/{id}` | ADMIN | Delete user |

Pagination: `?page=0&size=20&sort=createdAt,desc`

---

## Observability

| Endpoint | Purpose |
|---|---|
| `/actuator/health/liveness` | k8s liveness probe |
| `/actuator/health/readiness` | k8s readiness probe |
| `/actuator/prometheus` | Prometheus scrape target |
| `/actuator/circuitbreakers` | Circuit breaker state |

Distributed traces are exported to the OTLP endpoint configured via `OTEL_EXPORTER_OTLP_ENDPOINT`. Trace/span IDs appear in ECS structured logs, correlating logs to traces automatically.

---

## Packaging

```bash
# Build fat JAR
./mvnw package -DskipTests

# Build OCI image (Spring Boot buildpack — no Dockerfile needed)
./mvnw spring-boot:build-image

# Run the image
docker run -p 8080:8080 \
  -e DB_HOST=host.docker.internal \
  -e DB_USERNAME=postgres \
  -e DB_PASSWORD=postgres \
  -e DB_NAME=boilerplate \
  -e JWT_SECRET="$(openssl rand -base64 64)" \
  webflux-boilerplate:1.0.0
```

---

## What to add before going to production

1. **CORS** — restrict `allowedOriginPatterns` in `SecurityConfig` to your actual SPA origin.
2. **Secrets management** — connect Vault or AWS Secrets Manager via Spring Cloud Vault / `aws-secretsmanager-config`.
3. **Token revocation** — maintain a Redis blocklist for JTIs if logout is a requirement.
4. **Idempotency response replay** — extend `IdempotencyFilter` to cache and replay the original response body.
5. **Rate limiting** — add Spring Cloud Gateway or an in-process `RateLimiter` (Resilience4j has one) per client IP / API key.
6. **Contract tests** — add Spring Cloud Contract or Pact so downstream consumers catch breaking changes before deploy.
7. **Tuning** — revisit R2DBC pool sizes, circuit-breaker thresholds, and OTel sampling rate with real traffic patterns.
