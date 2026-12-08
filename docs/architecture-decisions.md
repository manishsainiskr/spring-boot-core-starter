# Architecture Decision Records (ADRs)

## ADR-001: Java 21 LTS & Spring Boot 3.5.x
- **Decision**: Target Java 21 LTS (`21.0.10` verified locally) with Spring Boot `3.5.16` BOM, `springdoc-openapi-starter-webmvc-ui:2.10.1`, MapStruct `1.6.3`, Lombok `1.18.36`, Resilience4j `2.2.0`, and AWS SDK v2 `2.30.x`.
- **Rationale**: Java 21 LTS is installed locally and fully supported across Spring Boot 3.5.x, Testcontainers, Spotless, and JaCoCo. Using Spring Boot BOM avoids version drift.

## ADR-002: Modular Monolith with Feature Packaging
- **Decision**: Organize domain capabilities into `modules/*` and technical adapters into `infrastructure/*` with ArchUnit boundary checks.
- **Rationale**: Avoids premature microservices overhead while preserving clean module boundaries.

## ADR-003: Dual-Frontend Auth Isolation (SPA Cookie vs. Authenticated BFF)
- **Decision**: Default `/api/v1/auth/*` endpoints serve browser SPAs via `HttpOnly` refresh cookies and never emit `refreshToken` in JSON. Dedicated `/api/v1/auth/bff/*` endpoints (authenticated with a server-side service secret) serve Next.js BFFs.
- **Rationale**: Prevents spoofed headers from leaking refresh tokens to browser clients.

## ADR-004: Opaque Hashed Refresh Tokens + Short-Lived JWT Access Tokens
- **Decision**: Access tokens are short-lived signed JWTs (`sub`, `iss`, `aud`, `iat`, `exp`, `jti`, `sid`) using RSA/EC/HMAC keys with `kid` rotation support; refresh tokens are opaque 256-bit random values hashed with SHA-256 in `auth_sessions`.
- **Rationale**: Enables instant session revocation, token family replay detection, and atomic rotation.

## ADR-005: Explicit MongoDB Replica Set Transaction Policy
- **Decision**: Multi-document atomic operations use Spring Data MongoDB transactions when `app.mongodb.transactions-enabled=true`. Production startup fails closed if transactional features are enabled without replica set support.
- **Rationale**: Prevents silent downgrade of atomic guarantees.
