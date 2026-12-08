# Release Checklist (`spring-boot-core-starter`)

- [x] Java 21 & Maven Enforcer rules pass locally
- [x] Spotless formatting passes locally (`spotless:apply` / `spotless:check`)
- [x] All 34 unit, MockMvc, contract, and ArchUnit tests pass locally
- [x] `LICENSE` file added (MIT)
- [x] GitHub Template Repository setting verified enabled (`is_template: true`)
- [x] `application-prod.yml` disables Swagger (`FEATURE_SWAGGER=false`) and Example module (`example-module: false`) and enforces secure cookies
- [x] `ProductionConfigValidator` fails closed on missing/weak production secrets
- [x] `scripts/setup.mjs`, `scripts/generate-module.mjs`, and `scripts/generate-crud.mjs` verified in isolated `%TEMP%` workspace
- [ ] **Pending Push & CI Run**: Push `InfrastructureIntegrationIT.java`, updated `.github/workflows/ci.yml`, `AUDIT_REPORT.md`, and `RELEASE_CHECKLIST.md` to `origin/main`
- [ ] **Pending GitHub Secret**: Ensure `NVD_API_KEY` is set in GitHub Repository Settings -> Secrets and variables -> Actions
- [ ] **Pending Hosted CI Verification**: Execute `.github/workflows/ci.yml` on `ubuntu-latest` (`./mvnw -B verify`, `docker compose` validation, `docker build`, live startup probe, OWASP Dependency-Check) and confirm all checks pass
- [ ] **Pending Release Tag**: Create `v1.0.0` tag only after hosted CI verification succeeds
