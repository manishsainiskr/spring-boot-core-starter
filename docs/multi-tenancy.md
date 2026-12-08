# Multi-Tenancy

Enabled via `app.features.multi-tenancy=true` (`FEATURE_MULTI_TENANCY=true`).
- `TenantResolutionFilter`: Resolves tenant from the authenticated `AuthenticatedUser.getTenantId()` (authoritative) or `X-Tenant-ID` header, rejects cross-tenant header spoofing with HTTP `403`, validates active tenant status, populates `TenantContext` + MDC, and always clears in `finally`.
