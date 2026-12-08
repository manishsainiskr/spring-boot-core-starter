# Security & Architecture Audit Report (`spring-boot-core-starter`)

**Date**: 2026-12-08  
**Runtime**: Java 21 (`21.0.10`), Spring Boot `3.5.16`, MongoDB, Maven `3.9.12`

## 1. Automated Checks Executed

| Check | Result | Notes |
| --- | --- | --- |
| `.\mvnw.cmd -o spotless:apply test` | **PASS** | 34 tests run, 0 failures, 0 errors, 0 skipped; Spotless clean across 181 Java files |
| `Phase8ArchUnitTest` | **PASS** | 4 ArchUnit rules enforced (controllers/repositories/services/entities boundaries) |
| Isolated 3-Config `%TEMP%` Verification | **PASS** | Base build, `generate-crud.mjs`, and `setup.mjs` package rename all compiled cleanly |
| Static Secret Scan (`src/`, `.env.example`) | **PASS** | `0` private key, AWS key, or GitHub token matches |
| JaCoCo Line Coverage (`jacoco.csv`) | **884 / 2494 lines (35.4%)** | Unit + MockMvc coverage; live integration/Testcontainers tests require Docker |

## 2. Unexecuted / Environment-Gated Checks

- **Docker Build (`Dockerfile`, `compose.yml`)**: Not executed locally because `docker` is not installed on this workstation.
- **Testcontainers / Live External Services**: MongoDB, Redis, RabbitMQ, SMTP (Mailpit), and S3 integration tests were not executed live against containers; behavior is covered via unit and MockMvc tests.
- **OWASP Dependency-Check**: Not executed in offline mode (requires NVD database download).

## 3. Security Controls Verified

- **Authentication & Token Hygiene**: Refresh tokens are SHA-256 hashed at rest, rotated atomically (`MongoTemplate.findAndModify`), and never exposed in browser SPA JSON responses (`AuthController` uses `HttpOnly` cookies; `BffAuthController` is gated by `BffServiceAuthenticationFilter`).
- **RBAC & Escalation Guardrails**: Dynamic permission evaluation (`PermissionEvaluationService`), system-role protection (`RoleService`), and last-`SUPER_ADMIN` protection.
- **OTP & Verification**: `SecureRandom` 6-digit codes, HMAC-SHA256 hashing (`OtpHasher`), resend cooldown, attempt limits, and atomic consumption.
- **File Storage & SSRF**: `FileSecurityValidator` (magic bytes, executable header block, path-traversal block) and `SsrfGuard` (blocks loopback, link-local/metadata, RFC1918, multicast, CGNAT).
- **Audit & Rate Limiting**: `SensitiveDataMasker` recursive redaction, `RateLimitFilter` HTTP `429` + `Retry-After`, `IdempotencyService` `409 Conflict` on payload mismatch, and `TenantResolutionFilter` cross-tenant spoofing rejection.
