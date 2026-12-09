# Release Checklist (`spring-boot-core-starter`)

- [x] Java 21 & Maven Enforcer rules pass
- [x] Spotless formatting passes (`spotless:check`)
- [x] All 38 unit, MockMvc, contract, security regression, and ArchUnit tests pass
- [x] Testcontainers integration tests (`InfrastructureIntegrationIT`: MongoDB 7.0 replica set, Redis 7.4, RabbitMQ 3.13, Mailpit) pass on hosted Ubuntu CI (Run `48219675767`)
- [x] Docker Compose config validation, Docker image build, and live Compose + JAR `/api/v1/health` startup pass on hosted Ubuntu CI (Run `48219675767`)
- [x] JaCoCo configured to merge Surefire + Failsafe (`target/jacoco.exec`, `append=true`)
- [x] `LICENSE` file added (MIT)
- [x] GitHub Template Repository setting verified enabled (`is_template: true`)
- [x] `application-prod.yml` disables Swagger (`FEATURE_SWAGGER=false`) and Example module (`example-module: false`) and enforces secure cookies
- [x] `ProductionConfigValidator` fails closed on missing/weak production secrets
- [x] `scripts/setup.mjs`, `scripts/generate-module.mjs`, and `scripts/generate-crud.mjs` verified in isolated `%TEMP%` workspace
- [ ] **Blocker 1 — OWASP Dependency-Check**: Configure `NVD_API_KEY` in GitHub Repository Settings -> Secrets and variables -> Actions, re-run `CI Release Verification`, and confirm `owasp` job passes with 0 CVSS >= 7 findings
- [ ] **Blocker 2 — Combined Critical Security Coverage**: Inspect `test-and-coverage-reports` / Step Summary on Run `48219675767` and raise critical auth/security coverage to >= 80% if still below target
- [ ] **Blocker 3 — Live Frontend E2E**: Pending verification via `fullstack-integration-starter` (do not modify `nextjs-core-starter` or `react-admin-starter`)
- [ ] **Release Tag**: Create `v1.0.0` tag only after all blockers pass and owner approves
