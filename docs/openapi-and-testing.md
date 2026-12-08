# OpenAPI & Testing

- **OpenAPI**: `OpenApiConfig` configures `bearerAuth` (JWT) and `refreshCookie` (`HttpOnly` cookie) security schemes; disabled in `prod` (`FEATURE_SWAGGER=false`).
- **Testing**: Run `./mvnw spotless:check test` for unit, MockMvc, security, infrastructure, and contract tests. JaCoCo reports are generated under `target/site/jacoco/`.
