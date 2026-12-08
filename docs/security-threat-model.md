# Security Threat Model

## 1. Trust Boundaries

1. **Browser -> Spring Boot API (SPA)**: Untrusted client. Authenticated via short-lived JWT access token (in-memory) + `HttpOnly` refresh cookie + `X-XSRF-TOKEN` double-submit CSRF cookie on mutating cookie endpoints.
2. **Next.js BFF -> Spring Boot API**: Trusted server-to-server client **only** when authenticated via `X-BFF-Service-Secret` / `Authorization` service credential or dedicated `/api/v1/auth/bff/*` endpoint gated by server-side service credentials. Arbitrary `X-Auth-Client-Type` headers from browsers are ignored.
3. **Spring Boot -> MongoDB / Redis / RabbitMQ / S3**: Internal infrastructure boundary; fail-closed in `prod` if required credentials or replica-set transaction guarantees are missing.

## 2. Mitigated Threats

| Threat | Mitigation |
| --- | --- |
| **BFF Impersonation / Spoofed Headers** | Server-only BFF endpoints require a configured constant-time-verified service secret (`X-Service-Secret` / service token). Never trust client-supplied `X-Auth-Client-Type` alone. |
| **Refresh Token Theft (XSS)** | SPA refresh tokens are stored exclusively in `HttpOnly`, `SameSite`, `Path=/api/v1/auth` cookies and never returned in SPA JSON responses. |
| **Refresh Token Replay / Race** | Opaque tokens are SHA-256 hashed at rest, bound to `tokenFamilyId`, and rotated atomically via MongoDB `findAndModify`. Reuse of a rotated token revokes the entire token family. |
| **Privilege Escalation & IDOR** | `@PreAuthorize` permission checks (`deny-by-default`), role-assignment scope checks, last-admin protection, and explicit ownership checks on user-owned files/notifications/sessions. |
| **Mass Assignment & NoSQL Injection** | Explicit request DTOs mapped with MapStruct; regex user inputs escaped via `Pattern.quote()`; sortable/filterable fields strictly allowlisted. |
| **Brute Force & Enumeration** | Rate limiting on login/OTP/reset/refresh; generic responses on forgot-password/OTP; keyed HMAC hashing + attempt caps on OTPs. |
| **Sensitive Data Leakage** | Recursive masking in audit logs and structured logs; no stack traces or internal DB details in `ApiErrorResponse`. |
