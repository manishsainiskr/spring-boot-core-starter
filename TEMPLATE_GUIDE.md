# Template Usage Guide (`spring-boot-core-starter`)

## 1. Initializing a New Project

Use `scripts/setup.mjs` to rename the Maven coordinates, application name, and Java base package in one idempotent step:

```bash
node scripts/setup.mjs \
  --name acme-orders-api \
  --group com.acme \
  --package com.acme.orders \
  --non-interactive
```

Use `--dry-run` first to preview changes without modifying files.

## 2. Scaffolding New Features

- **Minimal Module**:
  ```bash
  node scripts/generate-module.mjs catalog
  ```
- **Full CRUD Module (Entity, Repository, DTOs, MapStruct Mapper, Service, Controller, Test)**:
  ```bash
  node scripts/generate-crud.mjs Product --module catalog
  ```

## 3. Feature Flags (`app.features.*`)

Optional infrastructure is disabled by default so the starter boots cleanly with only MongoDB:

| Flag | Default | Purpose |
| --- | --- | --- |
| `FEATURE_REDIS` | `false` | Redis caching & distributed rate-limit store |
| `FEATURE_RABBITMQ` | `false` | RabbitMQ exchanges/queues & outbox publisher |
| `FEATURE_EMAIL` | `false` | SMTP email delivery (falls back to `NoOpEmailProvider`) |
| `FEATURE_S3_STORAGE` | `false` | AWS S3 storage (falls back to `LocalStorageProvider`) |
| `FEATURE_WEBSOCKET` | `false` | STOMP `/ws` endpoint with JWT CONNECT auth |
| `FEATURE_MULTI_TENANCY` | `false` | `TenantResolutionFilter` + `TenantContext` |
| `FEATURE_SWAGGER` | `true` (`false` in `prod`) | OpenAPI 3 & Swagger UI |
| `FEATURE_EXAMPLE_MODULE` | `true` (`false` in `prod`) | Reference `/api/v1/example-items` CRUD module |

## 4. Production Checklist

Before deploying with `SPRING_PROFILES_ACTIVE=prod`:
1. Provide a 32+ char `JWT_HMAC_SECRET` or RSA key pair (`JWT_RSA_PUBLIC_KEY` / `JWT_RSA_PRIVATE_KEY`).
2. Set `COOKIE_SECURE=true` and configure `CORS_ALLOWED_ORIGINS` with explicit HTTPS origins.
3. Keep `FEATURE_SWAGGER=false` and `FEATURE_EXAMPLE_MODULE=false`.
4. Ensure MongoDB replica set + `MONGODB_TRANSACTIONS_ENABLED=true`.
