package com.starter.core.common.constants;

/** Centralized HTTP header, API route prefix, and MDC key constants. */
public final class ApiConstants {

    public static final String API_V1_PREFIX = "/api/v1";
    public static final String BEARER_PREFIX = "Bearer ";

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
