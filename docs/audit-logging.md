# Audit Logging

- `@Auditable(action = "...", resourceType = "...")`: Intercepted by `AuditableAspect`, deferring persistence via `TransactionSynchronization.afterCommit` when a transaction is active.
- `SensitiveDataMasker`: Recursively redacts sensitive keys (`password`, `secret`, `token`, `otp`, `apiKey`, etc.) in maps and collections before saving to `audit_logs`.
- `AuditLogController`: Immutable read-only query API (`GET /api/v1/audit-logs`, requires `audit-logs.read`).
