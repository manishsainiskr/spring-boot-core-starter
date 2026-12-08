# RBAC & Permissions

- **Dynamic Authorities**: `PermissionEvaluationService` resolves active `Role` and `Permission` documents into `GrantedAuthority` strings evaluated via `@PreAuthorize("hasAuthority('...')")`.
- **Privilege-Escalation Guardrails**: Actors without `SUPER_ADMIN` cannot assign roles or permissions outside their own effective permission set (`UserService.assignRoles`, `RoleService.createRole`, `RoleService.assignPermissions`).
- **System-Role Protection**: `systemRole=true` roles cannot be deleted or deactivated, and the last `SUPER_ADMIN` cannot be stripped or deleted.
