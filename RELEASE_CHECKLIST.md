# Release Checklist (`spring-boot-core-starter`)

- [x] Java 21 & Maven Enforcer rules pass
- [x] Spotless formatting passes (`spotless:check` / `spotless:apply`)
- [x] All 34 unit, MockMvc, contract, and ArchUnit tests pass
- [x] `application-prod.yml` disables Swagger (`FEATURE_SWAGGER=false`) and Example module (`example-module: false`) and enforces secure cookies
- [x] `ProductionConfigValidator` fails closed on missing/weak production secrets
- [x] Multi-stage non-root `Dockerfile`, `compose.yml`, and `.github/workflows/ci.yml` present
- [x] `scripts/setup.mjs`, `scripts/generate-module.mjs`, and `scripts/generate-crud.mjs` verified in isolated `%TEMP%` workspace
- [ ] **Pending Owner Action**: Select and add `LICENSE` file (pending owner approval)
- [ ] **Pending Environment**: Run `docker build` and `compose.yml` + Testcontainers integration suite in a Docker-enabled environment
- [ ] **Pending Network**: Run `./mvnw dependency-check:check` (OWASP) in CI or online environment
