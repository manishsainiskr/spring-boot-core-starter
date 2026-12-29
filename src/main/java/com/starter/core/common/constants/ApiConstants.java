package com.starter.core.common.constants;

/** Centralized HTTP header, API route, and MDC key constants. */
public final class ApiConstants {

    public static final String API_V1_PREFIX = "/api/v1";
    public static final String BEARER_PREFIX = "Bearer ";

    public static final String ROUTE_AUTH = API_V1_PREFIX + "/auth";
    public static final String ROUTE_AUTH_BFF = ROUTE_AUTH + "/bff";
    public static final String ROUTE_SESSIONS = API_V1_PREFIX + "/sessions";
    public static final String ROUTE_AUTH_SESSIONS = ROUTE_AUTH + "/sessions";
    public static final String ROUTE_USERS = API_V1_PREFIX + "/users";
    public static final String ROUTE_ROLES = API_V1_PREFIX + "/roles";
    public static final String ROUTE_PERMISSIONS = API_V1_PREFIX + "/permissions";
    public static final String ROUTE_VERIFICATION_OTP = API_V1_PREFIX + "/verification/otp";
    public static final String ROUTE_FILES = API_V1_PREFIX + "/files";
    public static final String ROUTE_NOTIFICATIONS = API_V1_PREFIX + "/notifications";
    public static final String ROUTE_AUDIT_LOGS = API_V1_PREFIX + "/audit-logs";
    public static final String ROUTE_SETTINGS = API_V1_PREFIX + "/settings";
    public static final String ROUTE_HEALTH = API_V1_PREFIX + "/health";
    public static final String ROUTE_EXAMPLE_ITEMS = API_V1_PREFIX + "/example-items";

    public static final String HEADER_CORRELATION_ID = "X-Correlation-ID";
    public static final String HEADER_BFF_SERVICE_ID = "X-BFF-Service-Id";
    public static final String HEADER_BFF_SERVICE_SECRET = "X-BFF-Service-Secret";
    public static final String HEADER_TENANT_ID = "X-Tenant-ID";
    public static final String HEADER_FORWARDED_FOR = "X-Forwarded-For";
    public static final String HEADER_RATE_LIMIT_REMAINING = "X-RateLimit-Remaining";
    public static final String HEADER_RETRY_AFTER = "Retry-After";

    public static final String MDC_CORRELATION_ID = "correlationId";
    public static final String MDC_TENANT_ID = "tenantId";

    private ApiConstants() {}
}
