# Configuration & Profiles

All configuration is bound to validated `@ConfigurationProperties` classes (`AppProperties`, `SecurityProperties`, `FeatureFlagsProperties`).

- `application.yml`: Base defaults; optional integrations (`redis`, `rabbitmq`, `email`, `s3-storage`, `websocket`, `multi-tenancy`) default to `false`.
- `application-local.yml` / `application-dev.yml`: Developer-friendly defaults.
- `application-test.yml`: Isolated test settings (`migrations-enabled: false` where unit tests mock MongoDB).
- `application-prod.yml`: Enforces `cookie.secure=true`, `cookie.same-site=Strict`, `swagger=false`, `example-module=false`, and `ProductionConfigValidator` checks for strong JWT secrets.
