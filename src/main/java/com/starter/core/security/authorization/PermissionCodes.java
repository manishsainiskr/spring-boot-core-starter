package com.starter.core.security.authorization;

import java.util.List;

/** Centralized RBAC permission code constants. */
public final class PermissionCodes {

    public static final String DASHBOARD_VIEW = "dashboard.view";
    public static final String USERS_READ = "users.read";
    public static final String USERS_CREATE = "users.create";
    public static final String USERS_UPDATE = "users.update";
    public static final String USERS_DELETE = "users.delete";
    public static final String USERS_ASSIGN_ROLE = "users.assign-role";
    public static final String USERS_EXPORT = "users.export";

    public static final String ROLES_READ = "roles.read";
    public static final String ROLES_CREATE = "roles.create";
    public static final String ROLES_UPDATE = "roles.update";
    public static final String ROLES_DELETE = "roles.delete";
    public static final String ROLES_ASSIGN_PERMISSION = "roles.assign-permission";
    public static final String ROLES_MANAGE = "roles.manage";

    public static final String PERMISSIONS_READ = "permissions.read";
    public static final String AUDIT_LOGS_READ = "audit-logs.read";
    public static final String SETTINGS_MANAGE = "settings.manage";

    public static final String FILES_READ = "files.read";
    public static final String FILES_UPLOAD = "files.upload";
    public static final String FILES_DELETE = "files.delete";

    public static final List<String> CORE_PERMISSIONS =
            List.of(
                    DASHBOARD_VIEW,
                    USERS_READ,
                    USERS_CREATE,
                    USERS_UPDATE,
                    USERS_DELETE,
                    USERS_ASSIGN_ROLE,
                    USERS_EXPORT,
                    ROLES_READ,
                    ROLES_CREATE,
                    ROLES_UPDATE,
                    ROLES_DELETE,
                    ROLES_ASSIGN_PERMISSION,
                    ROLES_MANAGE,
                    PERMISSIONS_READ,
                    AUDIT_LOGS_READ,
                    SETTINGS_MANAGE,
                    FILES_READ,
                    FILES_UPLOAD,
                    FILES_DELETE);

    private PermissionCodes() {}
}
