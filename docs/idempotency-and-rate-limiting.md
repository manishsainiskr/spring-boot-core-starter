# Idempotency & Rate Limiting

- **Idempotency (`IdempotencyService`)**: Atomically reserves `(userId, operation, key)` in `idempotency_records` with a SHA-256 request payload hash. Reusing a key with a different payload throws `ConflictException` (`409`); reusing a completed key replays the stored response.
- **Rate Limiting (`RateLimitFilter`)**: Enforces endpoint-specific limits for login, OTP, and general `/api/**` routes using `RedisRateLimitStore` (when `app.features.redis=true`) or `InMemoryRateLimitStore`, returning HTTP `429` + `Retry-After`.
