# Payflow Wallet Service

Spring Boot backend service for Payflow wallets, double-entry ledger accounting, P2P transfers, top-ups, and transactional outbox event publishing.

## Tech Stack

- **Language & Runtime:** Java 21 (virtual threads enabled via `spring.threads.virtual.enabled: true`)
- **Framework:** Spring Boot `4.2.0` (Web MVC, Data JPA, Security, Validation, Actuator, DevTools)
- **Authentication:** Stateless JWT (`io.jsonwebtoken:jjwt` `0.12.6`) with BCrypt password/PIN hashing
- **Database & Migrations:** PostgreSQL 16 + Flyway (`flyway-database-postgresql`)
- **API Documentation:** SpringDoc OpenAPI / Swagger UI (`3.2.1`, Bearer JWT `bearerAuth`)
- **Testing:** JUnit 5, Mockito, MockMvc, Testcontainers (`postgres:16-alpine`)
- **Utilities:** Lombok, Jackson (`NON_NULL` serialization)
- **Local Infrastructure:** Docker Compose (`postgres:16-alpine`, `redis:7-alpine`, `apache/kafka:3.8.0` in KRaft mode, `provectuslabs/kafka-ui`)

## Current Project Context

**Module 1 (Foundation & Infrastructure)**, **Module 2 (`auth` — Users, Security & JWT)**, and **Module 3 (`wallet` — Wallets & Double-Entry Ledger)** are complete:

- **Application Entry Point:** `com.payflow.wallet.WalletServiceApplication` (`@ConfigurationPropertiesScan`)
- **Common Configuration (`com.payflow.wallet.common.config`):**
  - `AuditingConfig` — enables JPA auditing (`@EnableJpaAuditing`).
  - `JacksonConfig` — configures `JsonInclude.Include.NON_NULL` globally.
  - `OpenApiConfig` — configures OpenAPI info (`Payflow Wallet Service`, `v1`) and the `bearerAuth` HTTP Bearer JWT scheme.
- **Common DTOs & Error Handling (`com.payflow.wallet.common.dto`, `com.payflow.wallet.common.exception`):**
  - `ApiResponse<T>` and `ApiError` (with `FieldViolation`) in `common.dto`.
  - `BusinessException` (base exception carrying `HttpStatus` and `errorCode`), `PayflowException`, `ResourceNotFoundException`, and `ConflictException`.
  - `GlobalExceptionHandler` (`@RestControllerAdvice`) using RFC 7807 `ProblemDetail` as the single error response contract across validation errors (`MethodArgumentNotValidException`), `BusinessException` hierarchy, Spring Security 401/403 (`AuthenticationException`, `AccessDeniedException`), and unexpected errors.
- **Auth Module (`com.payflow.wallet.auth`):**
  - `domain` & `repository`: `User`, `UserRole`, `UserStatus`, `UserRepository` (validated against `users` table).
  - `security`: `JwtProperties`, `UserPrincipal`, `CustomUserDetailsService`, `JwtService` (dual `ACCESS` / `REFRESH` HS256 JWTs), `JwtAuthenticationFilter`, and stateless `SecurityConfig`.
  - `dto`, `service` & `controller`: `RegisterRequest`, `LoginRequest`, `RefreshTokenRequest`, `SetPinRequest`, `AuthResponse`, `UserprofileResponse` (with redacted `toString()`), `AuthService`, and `AuthController` (`/api/v1/auth/register`, `/login`, `/refresh`, `/me`, `/pin`).
  - `tests`: `JwtServiceTest`, `AuthServiceTest`, and `AuthControllerIntegrationTest`.
- **Wallet Module (`com.payflow.wallet.wallet`):**
  - `domain`: `Wallet` (minor-unit `long` balance, `@Version` optimistic locking, active/positive/overflow guards), `WalletStatus` (`ACTIVE`, `FROZEN`, `CLOSED`), `LedgerEntry` (immutable append-only audit line), and `LedgerEntryType` (`DEBIT`, `CREDIT`) validated against `wallets` and `ledger_entries`.
  - `repository`: `WalletRepository` (including single-row `findByIdForUpdate` and deadlock-safe ordered multi-wallet `findAllByIdInOrderByIdAsc` pessimistic locks) and `LedgerEntryRepository` (paginated newest-first history and transaction entry lookup).
  - `dto`, `service` & `controller`: `WalletResponse`, `LedgerEntryResponse`, `PagedResponse<T>`, `WalletService` (wallet provisioning, balance/ledger reads, atomic locked `credit`/`debit`; auto-called by `AuthService` on registration), and `WalletController` (`GET /api/v1/wallets/me`, `GET /api/v1/wallets/me/ledger` with `page`/`size` clamping, secured via `bearerAuth`).
  - `tests`: `WalletTest` (5 domain unit tests), `WalletServiceTest` (11 Mockito unit tests), and `WalletControllerIntegrationTest` (2 Testcontainers integration tests).
- **Payment Module (`com.payflow.wallet.payment`, In Progress — Steps 1–2 & DTOs Complete):**
  - `domain`: `Transaction` (immutable financial fields, unique `idempotencyKey`, enforced `PENDING` -> `COMPLETED` | `FAILED` transitions, `topUp`/`transfer`/`refund` factory helpers), `TransactionType` (`TOPUP`, `P2P_TRANSFER`, `REFUND`), and `TransactionStatus` (`PENDING`, `COMPLETED`, `FAILED`) validated against `transactions`.
  - `repository`: `TransactionRepository` (`findByIdempotencyKey`, `existsByIdempotencyKey`, paginated `findByWalletIdOrderByCreatedAtDesc`, and IDOR-safe `findByIdAndWalletId`).
  - `dto`: `TopUpRequest`, `TransferRequest` (with redacted `toString()` for `pin`), and `TransactionResponse`. *(Next up: `PaymentService`, `PaymentController`, and tests.)*
- **Upcoming Domain Packages (skeletons via `package-info.java`):**
  - `com.payflow.wallet.outbox` — Transactional outbox and Kafka publishing.

## Spring Profiles & Configuration

- `src/main/resources/application.yml` — Shared defaults (port `8080`, virtual threads, `open-in-view: false`, `ddl-auto: validate`, Flyway, Actuator, JWT structure; defaults active profile to `local`).
- `src/main/resources/application-local.yml` — Local Docker Compose settings (imports `.env`, connects to `localhost:5433/payflow_wallet`, enables SQL logging).
- `src/test/resources/application-test.yml` — Isolated test profile paired with `TestcontainersConfiguration` (`postgres:16-alpine` via `@ServiceConnection`) so integration tests never touch your local Docker database.

## Architecture & Design Diagrams

### 1. C4 Container Diagram (Overall Tech Stack & Services)

```mermaid
flowchart TB
    Client["Client App / Swagger UI (HTTPS / JSON)"]

    subgraph Payflow["Payflow Wallet System"]
        App["Wallet Service API (Spring Boot 4.2 / Java 21 + Virtual Threads, :8080)"]
        DB[("Primary Database (PostgreSQL 16 + Flyway, :5433)")]
        Redis[("Cache & Locks (Redis 7 AOF, :6379)")]
        Kafka[["Event Broker (Apache Kafka 3.8 KRaft, :9092 / :29092)"]]
        KafkaUI["Kafka UI Dashboard (provectuslabs/kafka-ui, :8081)"]
    end

    Consumers["Downstream Consumers (Notifications / Analytics)"]

    Client -->|"REST + Bearer JWT"| App
    App -->|"JDBC / JPA + Flyway"| DB
    App -->|"Idempotency & Rate Limits"| Redis
    App -->|"Outbox Relay publishes events"| Kafka
    KafkaUI -->|"Inspects topics & brokers"| Kafka
    Kafka -->|"Async domain events"| Consumers
```

### 2. P2P Transfer Sequence Diagram (Locking, Idempotency & Outbox -> Kafka)

```mermaid
sequenceDiagram
    autonumber
    actor Client
    participant Filter as JwtAuthenticationFilter
    participant Service as PaymentService
    participant Redis as Redis Cache
    participant DB as PostgreSQL (Wallets, Ledger, Outbox)
    participant Relay as Outbox Relay
    participant Kafka as Kafka Broker

    Client->>Filter: POST /api/v1/payments/transfer (Bearer JWT, Idempotency-Key, PIN)
    Filter->>Filter: Verify ACCESS JWT signature & expiry
    Filter->>Service: Forward authenticated UserPrincipal

    Service->>Redis: Check / acquire lock for Idempotency-Key
    alt Duplicate completed request
        Redis-->>Service: Cached transaction response
        Service-->>Client: 200 OK (idempotent replay, no double debit)
    else New transfer request
        Service->>DB: Verify transaction PIN & start @Transactional
        Note over Service,DB: Lock source & target wallets in deterministic UUID order (min id -> max id) to prevent deadlocks
        Service->>DB: SELECT ... FOR UPDATE on ordered wallets
        Service->>DB: Validate source balance >= amount
        Service->>DB: INSERT transactions (PENDING -> COMPLETED)
        Service->>DB: UPDATE wallets balances & optimistic version
        Service->>DB: INSERT 2 ledger_entries (DEBIT + CREDIT with balance_after)
        Service->>DB: INSERT outbox_events (status = PENDING, PAYMENT_COMPLETED)
        DB-->>Service: COMMIT atomic transaction
        Service->>Redis: Store idempotency result
        Service-->>Client: 201 Created (transfer completed)
    end

    loop Scheduled polling
        Relay->>DB: Fetch PENDING outbox_events (SKIP LOCKED)
        Relay->>Kafka: Publish PAYMENT_COMPLETED event
        Kafka-->>Relay: Broker ACK
        Relay->>DB: UPDATE outbox_events SET status = PUBLISHED, published_at = NOW()
    end
```

### 3. ER Diagram (Double-Entry Ledger & Outbox Schema)

```mermaid
erDiagram
    users {
        uuid id PK
        varchar email UK
        varchar full_name
        varchar password_hash
        varchar pin_hash
        varchar role
        varchar status
        timestamptz created_at
        timestamptz updated_at
    }

    wallets {
        uuid id PK
        uuid user_id FK
        varchar currency
        bigint balance
        varchar status
        bigint version
        timestamptz created_at
        timestamptz updated_at
    }

    transactions {
        uuid id PK
        varchar idempotency_key UK
        varchar type
        varchar status
        bigint amount
        varchar currency
        uuid source_wallet_id FK
        uuid target_wallet_id FK
        varchar description
        timestamptz created_at
        timestamptz updated_at
    }

    ledger_entries {
        uuid id PK
        uuid transaction_id FK
        uuid wallet_id FK
        varchar entry_type
        bigint amount
        bigint balance_after
        timestamptz created_at
    }

    outbox_events {
        uuid id PK
        varchar aggregate_type
        uuid aggregate_id
        varchar event_type
        jsonb payload
        varchar status
        timestamptz created_at
        timestamptz published_at
    }

    users ||--|| wallets : "owns (unique user_id)"
    wallets ||--o{ transactions : "source_wallet_id"
    wallets ||--o{ transactions : "target_wallet_id"
    transactions ||--o{ ledger_entries : "records DEBIT and CREDIT"
    wallets ||--o{ ledger_entries : "updates balance_after"
    transactions ||--o{ outbox_events : "emits aggregate_id"
```

### 4. Transaction State Machine Diagram (Financial State Safety)

```mermaid
stateDiagram-v2
    [*] --> PENDING : Create transaction with unique idempotency_key

    PENDING --> COMPLETED : Balance check passes + ordered locks + double-entry ledger + outbox committed
    PENDING --> FAILED : Insufficient balance, invalid PIN, suspended wallet, or validation error

    COMPLETED --> [*] : Immutable terminal state (reversals create a new REFUND transaction)
    FAILED --> [*] : Immutable terminal state (no balance or ledger mutation)
```

> **Outbox Event Lifecycle (`outbox_events.status`):** Events written alongside a `COMPLETED` transaction transition separately from `PENDING` -> `PUBLISHED` (on Kafka broker ACK) or `FAILED` (after retry exhaustion), keeping financial state decoupled from broker availability.

### 5. Deployment / Docker Topology Diagram (Containers, Ports & Volumes)

```mermaid
flowchart LR
    subgraph Host["Developer Machine (Windows Host - localhost)"]
        App["Spring Boot Wallet Service (:8080)"]
        LocalPG["Existing Local Postgres (:5432) - avoided via 5433"]
        Browser["Browser (Swagger :8080 / Kafka UI :8081)"]
    end

    subgraph Docker["Docker Compose Network (compose.yaml)"]
        PG[("payflow-postgres (postgres:16-alpine, :5432)")]
        Redis[("payflow-redis (redis:7-alpine, :6379)")]
        Kafka[["payflow-kafka (apache/kafka:3.8.0 KRaft, :9092 / :29092 / :9093)"]]
        KafkaUI["payflow-kafka-ui (provectuslabs/kafka-ui, :8080)"]

        PGVol[("Volume: postgres_data")]
        RedisVol[("Volume: redis_data")]
    end

    App -->|"localhost:5433 -> :5432"| PG
    App -->|"localhost:6379 -> :6379"| Redis
    App -->|"PLAINTEXT localhost:9092 -> :9092"| Kafka
    Browser -->|"http://localhost:8080"| App
    Browser -->|"http://localhost:8081 -> :8080"| KafkaUI
    KafkaUI -->|"PLAINTEXT_INTERNAL kafka:29092"| Kafka
    PG --- PGVol
    Redis --- RedisVol
```

## Database Schema

Flyway runs automatically on startup (`classpath:db/migration`) with `ddl-auto: validate` and `baseline-on-migrate: true`.

`V1__init_schema.sql` creates the following tables and indexes:

| Table            | Purpose                     | Key Columns & Constraints                                                                                                                                |
| ---------------- | --------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `users`          | User accounts & credentials | `id` (UUID PK), unique `email`, `password_hash`, `pin_hash`, `role` (`USER`), `status` (`ACTIVE`)                                                        |
| `wallets`        | User wallets                | `id` (UUID PK), unique `user_id` FK -> `users`, `currency` (`INR`), `balance` (`>= 0`), `version` (optimistic locking)                                   |
| `transactions`   | Payment & transfer records  | `id` (UUID PK), unique `idempotency_key`, `type` (`TOPUP`, `P2P_TRANSFER`, `REFUND`), `status`, `amount` (`> 0`), `source_wallet_id`, `target_wallet_id` |
| `ledger_entries` | Double-entry ledger lines   | `id` (UUID PK), `transaction_id` FK, `wallet_id` FK, `entry_type` (`DEBIT`, `CREDIT`), `amount` (`> 0`), `balance_after` (`>= 0`)                        |
| `outbox_events`  | Transactional outbox events | `id` (UUID PK), `aggregate_type`, `aggregate_id`, `event_type`, `payload` (`JSONB`), `status` (`PENDING`, `PUBLISHED`, `FAILED`)                         |

## Local Infrastructure

Defined in `compose.yaml` (reads credentials from `.env`; see `.env.example`):

| Service    | Container          | Port Mapping | Details                                                                                                                           |
| ---------- | ------------------ | ------------ | --------------------------------------------------------------------------------------------------------------------------------- |
| `postgres` | `payflow-postgres` | `5433:5432`  | DB: `payflow_wallet`, User/Password from `.env` (mapped to `5433` to avoid colliding with a local PostgreSQL on `5432`)            |
| `redis`    | `payflow-redis`    | `6379:6379`  | Append-only persistence enabled                                                                                                   |
| `kafka`    | `payflow-kafka`    | `9092:9092`  | KRaft single-node broker (`localhost:9092` for host apps, `kafka:29092` for Docker network containers)                            |
| `kafka-ui` | `payflow-kafka-ui` | `8081:8080`  | Connected to cluster `payflow-local` via `kafka:29092`                                                                            |

## Getting Started

### 1. Configure Environment & Start Docker Infrastructure

```bash
cp .env.example .env
docker compose up -d
```

### 2. Run Tests

On Windows (PowerShell):

```powershell
.\mvnw.cmd test
```

On macOS / Linux:

```bash
./mvnw test
```

The suite runs 46 tests across unit tests (`GlobalExceptionHandlerTest`, `JwtServiceTest`, `AuthServiceTest`, `WalletTest`, `WalletServiceTest`) and Testcontainers `postgres:16-alpine` integration tests (`AuthControllerIntegrationTest`, `WalletControllerIntegrationTest`, `WalletServiceApplicationTests`) using the `test` profile.

### 3. Run the Application

On Windows (PowerShell):

```powershell
.\mvnw.cmd spring-boot:run
```

On macOS / Linux:

```bash
./mvnw spring-boot:run
```

The service starts on port `8080` (`src/main/resources/application.yml`).

## Useful URLs

- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **OpenAPI Spec:** `http://localhost:8080/v3/api-docs`
- **Actuator Health:** `http://localhost:8080/actuator/health` (exposes `health`, `info`, `metrics`, `prometheus`)
- **Kafka UI:** `http://localhost:8081`
