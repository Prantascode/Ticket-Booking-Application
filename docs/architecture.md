# Architecture

> Living document. Sections marked **(planned)** describe the target design for later phases and may change. Decisions with trade-offs are recorded in `docs/design-notes/`.

## 1. Purpose and goals

A high-concurrency ticket booking platform. The hard problems it is built to solve:

- **No double-booking:** many users compete for the same seat at the same moment.
- **Safe payments:** retries and duplicate webhooks must never charge or confirm twice.
- **Reliable events:** a booking change and the message announcing it must never get out of sync.
- **Operability:** every request is traceable, and the system can be load-tested and observed.

## 2. Architecture style: modular monolith

One deployable Spring Boot application, split into modules with strict boundaries.

| Why | Cost |
|---|---|
| One process and one database: simple to build, run and debug | Boundaries are enforced by discipline, so they are enforced by tests (ArchUnit) |
| Real database transactions across modules | One module's failure can affect the whole process |
| No network calls or distributed deployment before they are needed | Scaling is all-or-nothing until a module is extracted |

A well-separated module can later be extracted into its own service. See the design note on why a modular monolith.

## 3. System context

```mermaid
flowchart LR
    Client[Web / API client] --> API

    subgraph API[Ticketing application - Spring Boot]
        direction TB
        F[CorrelationIdFilter] --> S[Spring Security]
        S --> M[Domain modules]
    end

    M --> PG[(PostgreSQL)]
    M -. planned .-> R[(Redis)]
    M -. planned .-> K[[Kafka]]
```

| Component | Role | Status |
|---|---|---|
| Spring Boot app (Java 21 / Spring Boot 4.1.2) | REST API and all business logic | In progress |
| PostgreSQL | System of record | In use |
| Redis | Fast seat holds with expiry, caching | Planned |
| Kafka | Asynchronous events between modules and consumers | Planned |

## 4. Modules

Base package: `com.pranta.ticketing`. Module names marked *(proposed)* are not final.

| Module | Responsibility | Status |
|---|---|---|
| `common` | Cross-cutting basics: `CorrelationIdFilter`, `GlobalExceptionHandler`, shared utilities | In use |
| `user` | User accounts and profile, password hashing, and user DTOs | In use |
| `security` | Authentication and authorization, JWT access and refresh tokens with rotation | In use |
| `catalog` *(proposed)* | Events, venues, seats | Planned |
| `booking` | Seat holds, the booking state machine, saga coordination | Planned |
| `payment` | Payment intents, idempotent processing, webhook handling | Planned |
| `outbox` | Reliable event publishing | Planned |

### Module rules

1. A module exposes a small public API (services, DTOs, events). Everything else is internal.
2. A module never reaches into another module's repositories or entities.
3. Cross-module reactions happen through events where possible, not direct calls.
4. These rules will be checked by `ModuleBoundaryTest` (ArchUnit) once there is code to enforce.

### Layering inside a module

```
controller  ->  service  ->  repository  ->  database
   (HTTP)      (business     (JPA/Hibernate)
                 rules)
```

Controllers handle HTTP only, services hold business rules and transactions, repositories talk to the database. Entities are not returned directly from the API; DTOs are.

## 5. Cross-cutting concerns

### Request tracing
- `CorrelationIdFilter` runs first, before Spring Security, so even rejected requests get an id.
- It reads `X-Correlation-Id` (validated) or generates a UUID, stores it in MDC, and echoes it in the response header.
- Console logs use Logstash-style structured logging. The request correlation id is available in MDC and in the configured log pattern.
- Validation and unexpected-error responses include `correlationId` in the problem body. The filter also echoes `X-Correlation-Id` on every response.

### Error handling
- `GlobalExceptionHandler` (`@RestControllerAdvice`) maps exceptions to RFC 9457 `ProblemDetail` responses.
- Validation failures return 400 with field errors.
- Unexpected errors return a generic 500 and log the details server-side only.
- Module-specific domain exceptions (for example "seat already held" as 409 or "not found" as 404) are planned as domain types are introduced.

### Security
- Spring Security protects the API. Unauthenticated requests receive 401.
- `/api/auth/**` is public for registration, login, refresh and logout. Swagger and the health endpoint are also public.
- All other routes require authentication.
- Passwords are stored with BCrypt.
- Stateless JWT access tokens and opaque, rotating refresh tokens are in use.

### JWT authentication architecture

The login and refresh flows return both an access token and a refresh token:

| Token | Format | Lifetime | Stored by the server | Purpose |
|---|---|---|---|---|
| Access token | Signed HMAC JWT | `JWT_ACCESS_EXPIRATION_MS` (15 minutes by default) | No server-side record | Authorizes protected API requests |
| Refresh token | Cryptographically random opaque token | `JWT_REFRESH_EXPIRATION_MS` (7 days by default) | Only its SHA-256 hash | Obtains a new access/refresh token pair |

The access-token subject is the normalized user email. It also contains `userId` and `role` claims when user details are available. The server signs it with `JWT_SECRET` and verifies both the signature and expiration on every protected request. Current authorities are loaded from PostgreSQL, so account changes such as disabling a user take effect without waiting for the access-token lifetime to end.

The refresh token is a 32-byte random value encoded in Base64 URL format. The raw value is returned to the client once and never stored in the database; only a SHA-256 hash is persisted in `refresh_tokens`. A random family id groups one login chain of rotated refresh tokens.

```mermaid

sequenceDiagram
    autonumber
    actor User
    participant Client as Client Application
    participant Auth as AuthController / AuthService
    participant JWT as JwtService
    participant Filter as JwtAuthenticationFilter
    participant API as Protected API

    rect rgb(245, 248, 250)
        Note over User,Auth: Login and Token Generation
        User->>Client: Enter User ID and Password
        Client->>Auth: POST /api/auth/login (userId, password)
        Auth->>Auth: Validate Credentials
        Auth->>JWT: Generate JWT Access Token
        Auth->>JWT: Generate Refresh Token
        JWT-->>Auth: Return Access Token + Refresh Token
        Auth-->>Client: Return Both Tokens
        Client->>Client: Store Tokens (Local Storage / HttpOnly Cookie)
    end

    rect rgb(245, 248, 250)
        Note over Client,API: Access Protected Resource
        Client->>API: Request API with JWT
        Note over Client,API: Authorization: Bearer <JWT Token>
        API->>Filter: Pass Request
        Filter->>JWT: Validate JWT
        JWT->>JWT: Verify Signature
        JWT->>JWT: Check Expiration
        JWT->>JWT: Validate Issuer and Audience

        alt JWT is Valid
            JWT-->>Filter: Token Valid
            Filter->>Filter: Extract User Information
            Filter->>Filter: Set SecurityContext
            Filter->>API: Continue Request
            API-->>Client: Response (200 OK)
        else JWT is Expired or Invalid
            JWT-->>Filter: Token Expired / Invalid
            Filter-->>Client: Authentication Required
        end
    end

    rect rgb(245, 248, 250)
        Note over Client,JWT: Refresh Token Flow
        Client->>Auth: POST /api/auth/refresh (expired JWT, refreshToken)
        Auth->>JWT: Validate Refresh Token

        alt Refresh Token is Valid and Not Expired
            JWT-->>Auth: Refresh Token Valid
            Auth->>JWT: Generate New JWT Access Token
            JWT-->>Auth: New Access Token
            Auth->>Auth: Generate / Renew Refresh Token
            Auth-->>Client: Return New Access Token + Refresh Token
            Client->>Client: Update Stored Tokens
            Note over Client,API: Use New JWT for Subsequent Requests
        else Refresh Token is Invalid or Expired
            JWT-->>Auth: Refresh Token Invalid
            Auth-->>Client: Reject Request (401 Unauthorized)
            Client->>Client: Redirect to Login
        end
    end
```



Security behavior:

- Protected requests are stateless: Spring does not create an HTTP session.
- A missing, malformed, expired or incorrectly signed access token leaves the security context unauthenticated, and Spring returns 401.
- Refresh-token reuse is treated as compromise: if a revoked token is submitted again, the service revokes every token in that refresh-token family.
- Logout is idempotent and revokes the current family when the supplied token is known and not already revoked.
- `jwt.secret`, database credentials and auth environment variables must be supplied through environment-specific secrets; they must not be committed to source control.

## 6. Data

- **PostgreSQL** is the system of record.
- **Flyway** applies versioned migrations from `src/main/resources/db/migration/`.
- Hibernate runs with `ddl-auto=validate`: it checks entities against the schema at startup and never changes it.
- Applied migrations are never edited. Changes are new migrations.
- The initial migration creates `users` and `refresh_tokens`. Refresh-token rows store only the SHA-256 hash, rotation family, expiry and revocation/replacement metadata; raw refresh tokens are never persisted.

## 7. Core flows

> **(planned)** Booking is the heart of the system. This is the intended shape, to be finalized in Phases 2 to 6.

### Booking lifecycle (draft state machine)

```mermaid
stateDiagram-v2
    [*] --> HELD: user holds a seat
    HELD --> PENDING_PAYMENT: checkout started
    HELD --> EXPIRED: hold timeout
    PENDING_PAYMENT --> CONFIRMED: payment succeeded
    PENDING_PAYMENT --> CANCELLED: payment failed or cancelled
    PENDING_PAYMENT --> EXPIRED: payment timeout
    CONFIRMED --> [*]
    CANCELLED --> [*]
    EXPIRED --> [*]
```

Only the transitions above are legal. Illegal ones are rejected and covered by `BookingStateMachineTest`.

### Concurrency (Phases 2 and 3)
- The database is the final authority on who holds a seat, so correctness never depends on Redis.
- Seat holds use database-level protection (locking or constraints) so two simultaneous requests cannot both succeed.
- `SeatHoldConcurrencyTest` fires 200 threads at one seat and asserts exactly one winner.
- **(planned, Phase 4)** Redis adds fast hold expiry and reduces database contention.

### Payments and idempotency (Phase 5)
- Every payment-affecting request carries an idempotency key, and repeating it returns the original result instead of repeating the work.
- Payment webhooks may arrive more than once, so processing is idempotent (`WebhookReplayTest`).

### Reliable events: outbox (Phase 6)
- A state change and its event are written in the **same database transaction** (outbox table).
- A separate publisher relays outbox rows to Kafka, so a crash can delay an event but never lose or invent one.
- Consumers must tolerate duplicates (`OutboxReliabilityTest`).

### Resilience and saga (Phase 7)
- A booking spans several steps (hold, pay, confirm), so failures are handled with a saga and compensating actions, not a distributed transaction (`BookingSagaTest`).
- External calls use timeouts, retries with backoff, and circuit breakers.

## 8. Testing strategy

| Level | What | Tooling |
|---|---|---|
| Unit | Business rules, state machine | JUnit 5 |
| Integration | Repositories, controllers, Flyway migrations against a **real** PostgreSQL | Spring Boot Test, Testcontainers (`postgres:15.3`) |
| Concurrency | Many threads against one seat | `SeatHoldConcurrencyTest` |
| Reliability | Duplicate webhooks, outbox delivery, token rotation | Dedicated tests per concern |
| Architecture | Module boundaries | ArchUnit (`ModuleBoundaryTest`) |

Integration tests share containers through `AbstractIntegrationTest`. A real database is used instead of H2 because locking, constraints and SQL dialect behavior must match production. See the design note on Testcontainers vs H2.

Current test layout under `src/test/java/com/pranta/ticketing`:

```
support/        AbstractIntegrationTest, TestDataFactory
ApplicationSmokeTest
user/           UserControllerTest, UserRepositoryTest, UserServiceTest
```

Dedicated `booking`, `payment`, `outbox`, `security`, and `architecture` test areas are planned with their matching implementation phases.

## 9. Build, CI and deployment

- **Build:** Java 21, Maven wrapper (`./mvnw`), and Spring Boot 4.1.2.
- **CI:** GitHub Actions (`.github/workflows/ci.yml`) checks out the code, sets up the JDK with Maven caching, and runs `./mvnw -B verify` on every push and pull request. Testcontainers works because GitHub runners include Docker.
- **Quality gates:** Spotless formatting check as part of `verify`, plus compilation and tests.
- **Local run:** Docker Compose. The app is published on host port 8085 (container port 8080). See the README "Run locally" section.
- The application also includes Spring Boot Actuator and Springdoc OpenAPI dependencies. Swagger UI and the exposed actuator endpoints follow Spring Boot defaults and the current security rules.

## 10. Observability (Phase 8, planned)

- Structured JSON logs with correlation ids (in place).
- **(planned)** Metrics and dashboards, distributed tracing, and load tests that validate the concurrency and throughput goals.

## 11. Roadmap

| Phase | Focus | Status |
|---|---|---|
| 0 | Foundation: Flyway, Testcontainers, CI, shared basics | Done |
| 1 | Core domain and basic security | Done |
| 2 to 3 | Booking and concurrency | Planned |
| 4 | Redis | Planned |
| 5 | Payments and idempotency | Planned |
| 6 | Kafka and outbox | Planned |
| 7 | Resilience and saga | Planned |
| 8 | Observability and load testing | Planned |
| 9 | Polish | Planned |

## 12. Decisions

| # | Decision | Reason | Where |
|---|---|---|---|
| 001 | Modular monolith | One deployable app with strict module boundaries is simpler to build, run and debug than microservices, and real database transactions work across modules. Boundaries are enforced with ArchUnit instead of the network. | Design note not written yet (planned: `docs/design-notes/001-foundations.md`) |
| 002 | Testcontainers over H2 | We want to test against the actual database behavior, not an imitation. Locking, constraints and SQL dialect differ between H2 and PostgreSQL, and this project depends on exactly those behaviors for seat holds. | Same note (not written yet) |
| 003 | Flyway with `ddl-auto=validate` | Versioned SQL migrations give the schema a reviewable history and make every environment identical. `validate` makes Hibernate only check that entities match the tables, so it can never change the schema silently like `update` does. | Same note (not written yet) |
| 004 | JWT for stateless API authentication | Signed, short-lived access JWTs allow Spring Security to authorize protected API requests without server-side session state, while the `sub`, `userId` and `role` claims provide identity and role context. Opaque rotating refresh tokens keep refresh credentials revocable and let the server detect reuse and revoke an entire token family. Raw refresh tokens are hashed at rest, and current user state is reloaded for each protected request. | `docs/architecture.md` - JWT authentication architecture |

New decisions get a new numbered note instead of rewriting old ones.
