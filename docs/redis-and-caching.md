# Redis & Caching

Enabled via `app.features.redis=true` (`FEATURE_REDIS=true`).
- `RedisConfig`: Configures `RedisCacheManager` with JSON serialization and 15-minute default TTL.
- `RedisCacheKeyBuilder`: Builds sanitized, tenant-aware keys (`{app}:{tenant|global}:{namespace}:{key}`).
- `RedisCacheService`: Records `app.cache.hit`, `app.cache.miss`, and `app.cache.error` Micrometer counters and supports explicit fail-open vs. `ExternalServiceException` semantics.
