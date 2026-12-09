# `spring-boot-core-starter` — Implementation Plan & Tasks

> **Repository**: `d:\workspace\tools\starter-kit\spring-boot-core-starter\` (independent Git repo, separate from `nextjs-core-starter` and `react-admin-starter`)
> **Target Runtime**: Java 21 LTS (`21.0.10` verified), Spring Boot `3.5.16` BOM, MongoDB, Maven `3.9.12` (with Maven Wrapper)
> **License**: MIT (`LICENSE`)

---

## Phase 0 — Mandatory Pre-Implementation Gate

- [x] Workspace inspection & independent Git repository initialization (`spring-boot-core-starter/.git`)
- [x] Java (`21.0.10`), Maven (`3.9.12`), Node (`v24.13.0`), and Docker (not installed) verification
- [x] Dependency compatibility verification (`Spring Boot 3.5.16`, `springdoc 2.10.1`, `MapStruct 1.6.3`, `Lombok 1.18.36`, `Resilience4j 2.2.0`, `AWS SDK v2`)
- [x] Frontend source inspection (`nextjs-core-starter` and `react-admin-starter`)
- [x] Created `docs/frontend-contract-matrix.md`
- [x] Created `docs/security-threat-model.md`
- [x] Created `docs/architecture-decisions.md`
- [x] Created `docs/authentication-contract.md`

---

## Phase 1 — Core Foundation

- [x] Initialize separate `spring-boot-core-starter/` workspace, Maven Wrapper (`mvnw`, `mvnw.cmd`), `.gitignore`, `.editorconfig`, `.dockerignore`, `.env.example`, `.vscode/`
- [x] Configure `pom.xml` with Spring Boot 3.5.16 BOM, Java 21, MapStruct + Lombok + `lombok-mapstruct-binding`, Spotless, Maven Enforcer, Surefire, Failsafe, JaCoCo, and OWASP Dependency-Check
- [x] Implement `CoreApplication.java` and type-safe validated `@ConfigurationProperties` (`AppProperties`, `SecurityProperties`, `JwtProperties`, `CorsProperties`, `CookieProperties`, `PaginationProperties`, `FeatureFlagsProperties`, `RateLimitProperties`, `StorageProperties`, `RealtimeProperties`)
- [x] Configure profiles (`application.yml`, `application-local.yml`, `application-dev.yml`, `application-test.yml`, `application-prod.yml`) with fail-closed production secret/security validation
- [x] Implement MongoDB foundation (auditing, UTC `Instant`, `BigDecimal`/`Decimal128` config, minimal `BaseDocument`, `SoftDeletable`, explicit index setup, versioned migration runner)
- [x] Implement standard API contracts (`ApiResponse<T>`, `ApiErrorResponse`, `FieldErrorItem`, `PageResponse<T>` with Spring Data `content`/`number`/`size`/`totalElements`/`totalPages`/`first`/`last` compatibility)
- [x] Implement `@RestControllerAdvice` global exception handler, custom exception hierarchy, machine-readable error codes, and `RequestCorrelationFilter` (MDC + `X-Correlation-ID`)
- [x] Implement custom Jakarta Bean Validation annotations (`@ValidObjectId`, `@ValidPassword`, `@ValidEnum`, `@ValidDateRange`, `@ValidPagination`) and shared utilities
- [x] Verify Phase 1: `mvnw.cmd clean test` and `spotless:check`

---

## Phase 2 — Authentication & Authorization

- [x] Implement `User`, `Role`, `Permission`, and `AuthSession` MongoDB entities with explicit unique/compound/TTL indexes
- [x] Implement password hashing (`Argon2id` / `BCrypt` configurable, default `BCrypt` or `Argon2`) and configurable admin bootstrapper (no hardcoded default passwords)
- [x] Implement JWT service (Nimbus JOSE / OAuth2 Resource Server compatible, minimal claims `sub`, `iss`, `aud`, `iat`, `exp`, `jti`, `sid`, key rotation support)
- [x] Implement opaque refresh token service (SHA-256 hashed at rest, token family ID, atomic rotation, reuse/replay detection, max sessions per user)
- [x] Implement Spring Security filter chain (`SecurityConfig`, `JwtAuthenticationFilter`, `CustomAuthenticationEntryPoint`, `CustomAccessDeniedHandler`, deny-by-default rules, CORS allowlist, CSRF strategy)
- [x] Implement dynamic RBAC permission evaluation service and `@PreAuthorize` support without hardcoded business roles, plus privilege-escalation prevention
- [x] Implement dual-frontend auth transport compatibility:
  - Browser SPA (`react-admin-starter`): `HttpOnly` refresh cookie + in-memory access token (never exposes refresh token in JSON)
  - Trusted Server BFF (`nextjs-core-starter`): authenticated `/api/v1/auth/bff/*` flow via `BffServiceAuthenticationFilter` returning refresh token for server-side BFF storage
- [x] Implement `/api/v1/auth` endpoints (`login`, `refresh`, `logout`, `logout-all`, `me`, `session`, `register`, `change-password`) and `/api/v1/sessions`
- [x] Verify Phase 2: unit + MockMvc security, refresh rotation, replay, and privilege-escalation tests

---

## Phase 3 — User Management & Verification

- [x] Implement User CRUD module (`src/main/java/.../modules/user/`) with MapStruct DTOs, mass-assignment protection, status transitions, role assignment, and `MongoTemplate` safe search/filtering/sorting
- [x] Implement Role & Permission management modules (`modules/role/`, `modules/permission/`) with system-role protection and escalation guardrails
- [x] Implement OTP & Verification module (`modules/verification/`) with `SecureRandom` OTP, HMAC/keyed hash, attempt limits, resend cooldown, replay prevention, generic responses, and configurable MongoDB/Redis store
- [x] Verify Phase 3: user search/pagination, role/permission, and OTP replay/cooldown tests

---

## Phase 4 — Infrastructure Integrations

- [x] Implement optional Redis infrastructure (`infrastructure/redis/`): conditional config (`app.features.redis`), cache key conventions, tenant-aware keys, metrics, and explicit failure semantics
- [x] Implement optional RabbitMQ + Transactional Outbox (`infrastructure/messaging/`): conditional config, exchanges/queues/DLQ, message envelope, publisher confirms, idempotent consumer base, and scheduled outbox publisher
- [x] Implement Email module (`infrastructure/email/`): `EmailService`, `EmailTemplateService`, `EmailProvider` (SMTP + Thymeleaf templates for welcome, verification, OTP, password reset, password changed, login alert, status update)
- [x] Implement File Storage module (`infrastructure/storage/`, `modules/file/`): `StorageProvider` (`LocalStorageProvider`, `S3StorageProvider` via AWS SDK v2), magic-byte/MIME validation, path-traversal prevention, private default, ownership checks
- [x] Implement External HTTP client (`RestClient` + Resilience4j circuit breaker/retry + SSRF guard) and Background Jobs (`infrastructure/scheduling/` + graceful shutdown)
- [x] Verify Phase 4: disabled-by-default isolation tests, storage validation, outbox, and email template tests

---

## Phase 5 — Common Application Modules

- [x] Implement Notification module (`modules/notification/`): `IN_APP` + `EMAIL` channels, SMS/PUSH provider contracts, action URL validation, unread count, mark read/all read
- [x] Implement optional WebSocket realtime infrastructure (`infrastructure/websocket/`): authenticated STOMP `/user/queue/notifications`, origin allowlist, no token in URL
- [x] Implement Audit Logging module (`modules/audit/`): `@Auditable` aspect (`AFTER_COMMIT` / transaction-safe), recursive sensitive-field masking, immutable query API
- [x] Implement Settings module (`modules/settings/`), Idempotency (`Idempotency-Key` atomic reservation + payload fingerprint), Rate Limiting (IP/user/endpoint, Redis + dev in-memory fallback), and optional Multi-Tenant foundation (`modules/tenant/`)
- [x] Verify Phase 5: audit masking, idempotency conflict, rate limit 429, and tenant isolation tests

---

## Phase 6 — Frontend Integration & OpenAPI

- [x] Configure SpringDoc OpenAPI + Swagger UI (disabled in `prod` by default) with JWT + Cookie security schemes and DTO examples
- [x] Add contract tests validating `nextjs-core-starter` (BFF + Spring Boot adapter) and `react-admin-starter` (HttpOnly cookie + SPA + `springBootApiAdapter` pagination/errors)
- [x] Verify Phase 6: OpenAPI spec generation & contract tests

---

## Phase 7 — Developer Automation & Reference Module

- [x] Implement `ExampleResource` (`modules/example/`, disabled in `prod` by default) demonstrating full architecture
- [x] Implement cross-platform `scripts/setup.mjs` (Maven/package rename, config update, idempotent, traversal-safe)
- [x] Implement `scripts/generate-module.mjs` and `scripts/generate-crud.mjs` generating compile-ready modules + tests
- [x] Create `README.md`, `CHANGELOG.md`, `TEMPLATE_GUIDE.md`, and `docs/*.md` guides (with Mermaid diagrams; license pending owner approval)
- [x] Verify Phase 7: generator compile tests + `mvnw.cmd -o spotless:apply test`

---

## Phase 8 — Production Readiness

- [x] Expand unit, MockMvc, ArchUnit architecture boundary, and security regression tests (38 Surefire tests + 4 `InfrastructureIntegrationIT` tests passing; JaCoCo configured to merge Surefire + Failsafe)
- [x] Create multi-stage non-root `Dockerfile`, `compose.yml` (profiles for MongoDB, Redis, RabbitMQ, Mailpit), `.github/workflows/ci.yml`
- [x] Execute isolated 3-config fresh-project verification in `%TEMP%` (minimal, CRUD generator, renamed client project) and clean up
- [x] Verify hosted Ubuntu CI (`Run 48219675767`: Testcontainers, Docker build, Compose live startup passed; `owasp` job blocked pending `NVD_API_KEY` secret)
- [x] Deliver updated `AUDIT_REPORT.md` & `RELEASE_CHECKLIST.md` (live frontend E2E pending `fullstack-integration-starter`; `v1.0.0` tag held pending OWASP + coverage gates)
