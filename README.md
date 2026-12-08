# spring-boot-core-starter

Enterprise-grade, modular, security-first **Spring Boot 3.5 + Java 21 + MongoDB** backend starter kit designed to pair seamlessly with `nextjs-core-starter` (trusted server BFF) and `react-admin-starter` (browser SPA with `HttpOnly` refresh cookies).

> **License**: MIT ([LICENSE](LICENSE))

---

## Architecture Overview

```mermaid
flowchart LR
    SPA["react-admin-starter (SPA)"] -->|"HttpOnly Cookie + Bearer JWT"| Sec["SecurityFilterChain"]
    BFF["nextjs-core-starter (BFF)"] -->|"X-BFF-Service-Id/Secret + /api/v1/auth/bff/*"| Sec
    Sec --> RL["RateLimitFilter"]
    RL --> Tenant["TenantResolutionFilter (optional)"]
    Tenant --> API["REST Controllers (/api/v1/*)"]
    API --> Svc["Domain Services + @Auditable"]
    Svc --> Mongo["MongoDB (BaseDocument + Migrations)"]
    Svc --> Outbox["OutboxService -> RabbitMQ (optional)"]
    Svc --> Redis["RedisCacheService (optional)"]
    Svc --> Storage["StorageProvider (Local / S3)"]
```

## Quick Start

1. **Copy environment template**:
   ```bash
   cp .env.example .env
   ```
2. **Run tests & formatting check**:
   ```bash
   ./mvnw spotless:check test
   ```
3. **Start locally** (with MongoDB running on `localhost:27017`):
   ```bash
   ./mvnw spring-boot:run -Dspring-boot.run.profiles=local
   ```
4. **Customize for a new project**:
   ```bash
   node scripts/setup.mjs --name my-service --group com.acme --package com.acme.myservice --non-interactive
   ```
5. **Generate a new module or CRUD resource**:
   ```bash
   node scripts/generate-module.mjs billing
   node scripts/generate-crud.mjs Invoice --module billing
   ```

## Core Modules

- **Auth & Sessions** (`/api/v1/auth/**`, `/api/v1/sessions`): Nimbus JOSE JWT, SHA-256 hashed opaque refresh tokens with atomic rotation & replay detection, dual SPA/BFF transport.
- **Users, Roles & Permissions** (`/api/v1/users`, `/api/v1/roles`, `/api/v1/permissions`): Dynamic RBAC with privilege-escalation guardrails and system-role protection.
- **OTP Verification** (`/api/v1/verification/otp/**`): `SecureRandom` 6-digit OTPs, HMAC-SHA256 hashing, cooldown & attempt limits, atomic consumption.
- **Files** (`/api/v1/files`): Local or AWS S3 storage, magic-byte/MIME validation, path-traversal protection, private by default with ownership checks.
- **Notifications, Audit, Settings, Idempotency, Rate Limiting**: In-app/email/SMS/push contracts, optional STOMP WebSocket, `@Auditable` with recursive secret masking, `Idempotency-Key` reservation, and Redis/in-memory rate limiting.

## Documentation

See [`TEMPLATE_GUIDE.md`](TEMPLATE_GUIDE.md) and the [`docs/`](docs/) directory for detailed guides.
