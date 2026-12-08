# Security & Architecture Audit Report (`spring-boot-core-starter`)

**Date**: 2026-12-08  
**Base Commit**: `d5df994` (pending CI release-verification commit)  
**Runtime**: Java 21 (`21.0.10`), Spring Boot `3.5.16`, MongoDB, Maven `3.9.12`

## 1. Local Automated Checks Executed

| Check | Result | Notes |
| --- | --- | --- |
| `.\mvnw.cmd -o spotless:apply test` | **PASS** | 34 tests run, 0 failures, 0 errors, 0 skipped; Spotless clean |
| `Phase8ArchUnitTest` | **PASS** | 4 ArchUnit rules enforced (controller/repository/service/entity boundaries) |
| `Phase6ContractOpenApiTest` | **PASS** | MockMvc contract tests for BFF (`nextjs-core-starter`), SPA (`react-admin-starter`), `PageResponse`, `ApiErrorResponse`, and OpenAPI schemes |
| Isolated 3-Config `%TEMP%` Verification | **PASS** | Base build, `generate-crud.mjs`, and `setup.mjs` package rename all compiled cleanly |
| Static Secret Scan (`src/`, `.env.example`) | **PASS** | `0` private key, AWS key, or GitHub token matches |

## 2. JaCoCo Coverage Breakdown (Local Unit + MockMvc)

- **Overall Line Coverage**: `884 / 2494` lines (**35.4%**)
- **Critical Auth & Security Packages** (`com.starter.core.security.*`, `com.starter.core.modules.auth.*`, `com.starter.core.modules.session.*`): `147 / 676` lines (**21.7%**)
  - *Note*: `SessionService`, `AuthService`, `SecurityConfig`, `JwtAuthenticationFilter`, and `MongoMigrationRunner` rely on live MongoDB/container integration (`InfrastructureIntegrationIT`) for full execution coverage.

## 3. Frontend Contract Verification Status

- **Verified via MockMvc**: `Phase6ContractOpenApiTest` validates `BffAuthController` (`/api/v1/auth/bff/login`), `AuthController` (`HttpOnly` refresh cookie, no `refreshToken` in JSON), `PageResponse` (`number`, `size`, `totalElements`, `first`, `last`), `ApiErrorResponse` (`fieldErrors`), and unwrapped `/api/v1/health`.
- **Not Executed**: Live end-to-end HTTP/browser integration against running `nextjs-core-starter` and `react-admin-starter` processes.

## 4. Pending Hosted GitHub Actions CI Checks

Because Docker is not installed locally and `NVD_API_KEY` is configured as a GitHub Actions secret, the following checks are configured in `.github/workflows/ci.yml` (`verify` job) and await execution on `ubuntu-latest`:
- `InfrastructureIntegrationIT` (Testcontainers): MongoDB 7.0 replica set transactions & rollback, unique index enforcement, concurrent refresh token rotation, Redis 7.4, RabbitMQ 3.13 + Outbox, and Mailpit SMTP delivery.
- `docker compose --profile full config -q`, `docker build`, and live container startup + `/api/v1/health` probe.
- OWASP Dependency-Check (`dependency-check:check`) using `${{ secrets.NVD_API_KEY }}` (fails explicitly if secret is missing).

## 5. Repository & Release Status

- **GitHub Template Repository**: Enabled (`is_template: true` on `manishsainiskr/spring-boot-core-starter`).
- **`v1.0.0` Release Tag**: Does not exist yet (held until hosted CI release verification passes).
