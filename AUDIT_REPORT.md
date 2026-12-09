# Security & Architecture Audit Report (`spring-boot-core-starter`)

**Date**: 2026-12-09  
**Verified Commit**: `d0b1cd7d2327f8e9fef07a3ab62e053524bebabe`  
**GitHub Actions Run**: [`48219675767`](https://github.com/manishsainiskr/spring-boot-core-starter/actions/runs/48219675767)  
**Runtime**: Java 21 (`21.0.10`), Spring Boot `3.5.16`, MongoDB 7.0, Redis 7.4, RabbitMQ 3.13, Maven `3.9.12`

## 1. Hosted GitHub Actions CI Results (`ubuntu-latest`, Run `48219675767`)

| Check | Status | Notes |
| --- | --- | --- |
| Maven Wrapper & Spotless Formatting | **PASSED** | `mvnw` (`100755`), `spotless:check` |
| Unit, MockMvc, ArchUnit & Contract Tests (Surefire) | **PASSED** | 38 tests, 0 failures, 0 errors, 0 skipped |
| Testcontainers Integration Tests (`InfrastructureIntegrationIT`) | **PASSED** | 4 ITs: MongoDB 7.0 replica set, Redis 7.4, RabbitMQ 3.13, Mailpit |
| Docker Compose Config & Docker Image Build | **PASSED** | `docker compose --profile full config -q` + `docker build` |
| Live Docker Compose Services & App Startup | **PASSED** | All services healthy + `/api/v1/health` returned `{"status":"ok"}` |
| OWASP Dependency-Check (`owasp` job) | **FAILED (Blocked)** | Repository secret `NVD_API_KEY` is not yet configured in GitHub Actions |

## 2. JaCoCo Coverage Results

- **Surefire + Failsafe Merging**: Configured `jacoco:prepare-agent` and `jacoco:prepare-agent-integration` in `pom.xml` to append to `target/jacoco.exec` and generate `report-verify` in the `verify` phase.
- **Local Surefire Coverage (38 tests, `d0b1cd7`)**:
  - **Overall Line Coverage**: `1118 / 2503` (**44.7%**)
  - **Overall Branch Coverage**: `263 / 712` (**36.9%**)
  - **Critical Auth & Security Line Coverage** (`com.starter.core.security.*`, `com.starter.core.modules.auth.*`, `com.starter.core.modules.session.*`): `377 / 676` (**55.8%**)
  - **Critical Auth & Security Branch Coverage**: `89 / 198` (**44.9%**)
- **Hosted CI Combined Coverage (Surefire + Failsafe)**:
  - Computed and published to GitHub Actions Step Summary + artifact `test-and-coverage-reports` on Run [`48219675767`](https://github.com/manishsainiskr/spring-boot-core-starter/actions/runs/48219675767).
  - *Access Note*: GitHub's REST artifact download endpoint returns `401 Requires authentication` without a GitHub token, so exact combined CI numbers must be read from the GitHub Actions UI Step Summary / downloaded artifact.
- **Key Uncovered Paths Locally**: `SecurityConfig` filter chain wiring (101 lines, exercised in Spring Boot context on CI), `BffAuthController` / `SessionController` HTTP endpoints, and `JwtService` RSA key-rotation branches.

## 3. Frontend Integration Status

- **MockMvc Contract Tests**: **PASSED** (`Phase6ContractOpenApiTest` validates `BffAuthController`, `AuthController` HttpOnly cookie, `PageResponse`, `ApiErrorResponse`, and `/api/v1/health`).
- **Live Frontend E2E**: **PENDING** — will be verified in the upcoming `fullstack-integration-starter` project without modifying `nextjs-core-starter` or `react-admin-starter`.

## 4. Repository & Release Status

- **GitHub Template Repository**: **ENABLED** (`is_template: true` on `manishsainiskr/spring-boot-core-starter`).
- **`v1.0.0` Release Tag**: **DOES NOT EXIST** (held in Release Candidate status until `NVD_API_KEY` OWASP scan passes, combined critical security coverage >= 80% is confirmed, and live frontend E2E is completed).
