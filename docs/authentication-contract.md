# Authentication & Session Lifecycle Contract

## 1. Endpoints (`/api/v1/auth`)

- `POST /api/v1/auth/login` — Authenticates email/password. Sets `HttpOnly` refresh cookie (`Path=/api/v1/auth`) and returns `{ user, accessToken, expiresInSeconds }`.
- `POST /api/v1/auth/refresh` — Reads `HttpOnly` refresh cookie, validates session & token family atomically, rotates refresh token, sets new cookie, returns `{ accessToken, expiresInSeconds }`.
- `POST /api/v1/auth/logout` — Revokes current session from cookie/JWT `sid` and clears refresh cookie.
- `POST /api/v1/auth/logout-all` — Revokes all active sessions for the authenticated user.
- `GET /api/v1/auth/me` — Returns current `AuthUserResponse`.
- `GET /api/v1/auth/session` — Returns `{ authenticated, user, sessionId, expiresAt }`.
- `POST /api/v1/auth/register` — Optional (`app.features.registration=true`).
- `POST /api/v1/auth/forgot-password` / `reset-password` / `change-password`.

## 2. Trusted BFF Endpoints (`/api/v1/auth/bff/*`)

- Protected by `BffServiceAuthenticationFilter`: requires `X-BFF-Service-Id` + `X-BFF-Service-Secret` matching configured server-side credentials (constant-time comparison).
- `POST /api/v1/auth/bff/login` — Returns `{ user, accessToken, refreshToken, expiresInSeconds }`.
- `POST /api/v1/auth/bff/refresh` — Accepts `{ refreshToken }`, rotates atomically, returns `{ accessToken, refreshToken, expiresInSeconds }`.
- `POST /api/v1/auth/bff/logout` — Accepts `{ refreshToken }` and revokes the session.

## 3. Refresh Token Rotation & Concurrency Policy

1. Each login creates a `tokenFamilyId` and stores `SHA-256(refreshToken)` in `auth_sessions`.
2. Rotation uses an atomic MongoDB `findAndModify` matching `(id, refreshTokenHash, status=ACTIVE)`.
3. **Concurrent Same-Session Refresh**: Only one request wins the atomic swap; a second concurrent request with the already-rotated token sees `refreshTokenHash` mismatch -> triggers **reuse detection**, revokes the `tokenFamilyId`, and returns `401 REFRESH_TOKEN_REUSED` (no broad grace window that weakens replay security).
4. **Access Token Behavior After Logout/Suspension/Password Change**: Access tokens are short-lived (default 15 minutes). Sensitive endpoints and `/auth/me` validate active `sid` session status and `passwordChangedAt <= iat` + user `ACTIVE` status via `SessionValidationService` (optionally cached in Redis with explicit invalidation on logout/suspension/role change).
