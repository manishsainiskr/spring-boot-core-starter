# Changelog

All notable changes to `spring-boot-core-starter` are documented in this file.

## [1.0.0-rc.1] - 2026-12-09

### Added
- **Release Verification**: Added `InfrastructureIntegrationIT` (MongoDB 7.0 replica set, Redis 7.4, RabbitMQ 3.13, Mailpit), `Phase8SecurityCoverageTest` (38 total Surefire tests + 4 Failsafe ITs), JaCoCo Surefire+Failsafe merging, and hosted GitHub Actions verification (Run `48219675767`).

## [1.0.0-alpha] - 2026-12-08

### Added
- **Phase 0 & 1**: Spring Boot 3.5.16 + Java 21 + MongoDB foundation, `ApiResponse`/`ApiErrorResponse`/`PageResponse`, `GlobalExceptionHandler`, `RequestCorrelationFilter`, custom validators, `MongoMigrationRunner`, and Spotless/Enforcer/JaCoCo.
- **Phase 2**: Dual-frontend authentication (`AuthController` HttpOnly cookie SPA + `BffAuthController` service-authenticated BFF), `JwtService`, `SessionService` with atomic refresh rotation & replay detection, dynamic RBAC `PermissionEvaluationService`, and `AdminBootstrapRunner`.
- **Phase 3**: `UserController`, `RoleController`/`RoleService`, `PermissionController`/`PermissionService`, and `VerificationController`/`VerificationService` (HMAC-SHA256 OTP).
- **Phase 4**: Conditional `RedisConfig`/`RedisCacheService`, `OutboxService`/`RabbitMqConfig`/`OutboxPublisherJob`, `EmailService` with Thymeleaf templates, `LocalStorageProvider`/`S3StorageProvider` + `FileSecurityValidator`, `ResilientExternalHttpClient` + `SsrfGuard`, and `SchedulingConfig`.
- **Phase 5**: `NotificationService`/`NotificationController`, conditional `WebSocketConfig` + `StompJwtChannelInterceptor`, `@Auditable` + `SensitiveDataMasker`, `SettingsController`, `IdempotencyService`, `RateLimitFilter`, and optional `TenantResolutionFilter`.
- **Phase 6**: `OpenApiConfig` (disabled in `prod` by default) and frontend contract tests for `nextjs-core-starter` and `react-admin-starter`.
- **Phase 7**: `ExampleItemController` reference module, `scripts/setup.mjs`, `scripts/generate-module.mjs`, `scripts/generate-crud.mjs`, and documentation suite.
