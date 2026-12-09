# Security & Architecture Audit Report (`spring-boot-core-starter`)

**Date**: 2026-12-08  
**Verified Commit**: `34f3eeef8db8ff64d667480fe169c002abcec3cb`  
**GitHub Actions Run**: [`48122234275`](https://github.com/manishsainiskr/spring-boot-core-starter/actions/runs/48122234275)  
**Runtime**: Java 21 (`21.0.10`), Spring Boot `3.5.16`, MongoDB 7.0, Redis 7.4, RabbitMQ 3.13, Maven `3.9.12`

## 1. Hosted GitHub Actions CI Results (`ubuntu-latest`, Run `48122234275`)

| Check | Result | Notes |
| --- | --- | --- |
| Maven Wrapper & Spotless Formatting | **PASS** | `mvnw` (`100755`), `spotless:check` |
| Unit, MockMvc, ArchUnit & Contract Tests (Surefire) | **PASS** | 34 tests, 0 failures, 0 errors, 0 skipped |
| Testcontainers Integration Tests (`InfrastructureIntegrationIT`) | **PASS** | 4 ITs: MongoDB 7.0 replica set, Redis 7.4, RabbitMQ 3.13, Mailpit |
| Docker Compose Config & Docker Image Build | **PASS** | `docker compose --profile full config -q` + `docker build` |
| Live Docker Compose Services & App Startup | **PASS** | All services healthy + `/api/v1/health` returned `{"status":"ok"}` |
| OWASP Dependency-Check (`owasp` job) | **FAIL** | Blocked explicitly because repository secret `NVD_API_KEY` is not configured |

## 2. Local & Isolated Verification

- **Isolated 3-Config `%TEMP%` Verification**: **PASS** (base build, `generate-crud.mjs`, and `setup.mjs` package rename all compiled cleanly).
- **Static Secret Scan (`src/`, `.env.example`)**: **PASS** (`0` private key, AWS key, or GitHub token matches).

## 3. JaCoCo Coverage Breakdown

- **Local Unit + MockMvc Only** (before Testcontainers `InfrastructureIntegrationIT`):
  - **Overall Line Coverage**: `884 / 2494` lines (**35.4%**)
  - **Critical Auth & Security Packages** (`com.starter.core.security.*`, `com.starter.core.modules.auth.*`, `com.starter.core.modules.session.*`): `147 / 676` lines (**21.7%**)
- **Hosted CI Combined Report (Surefire + Failsafe)**:
  - Generated and uploaded in artifact `test-and-coverage-reports` on run [`48122234275`](https://github.com/manishsainiskr/spring-boot-core-starter/actions/runs/48122234275) (exact combined numbers are in the CI step log / downloadable artifact; critical auth/security target remains 80%).

## 4. Frontend Contract Verification Status

- **Verified via MockMvc**: `Phase6ContractOpenApiTest` validates `BffAuthController` (`/api/v1/auth/bff/login`), `AuthController` (`HttpOnly` refresh cookie, no `refreshToken` in JSON), `PageResponse` (`number`, `size`, `totalElements`, `first`, `last`), `ApiErrorResponse` (`fieldErrors`), and unwrapped `/api/v1/health`.
- **Not Executed**: Live end-to-end HTTP/browser integration against running `nextjs-core-starter` and `react-admin-starter` processes.

## 5. Repository & Release Status

- **GitHub Template Repository**: Enabled (`is_template: true` on `manishsainiskr/spring-boot-core-starter`).
- **`v1.0.0` Release Tag**: Does not exist yet (held until `NVD_API_KEY` is configured, OWASP Dependency-Check passes, and critical security coverage / live frontend E2E gates are reviewed).
