package com.starter.core.security.config;

/** Centralized security route matchers for public access, CSRF exemptions, and Swagger UI. */
public final class SecurityEndpointConstants {

    public static final String[] PUBLIC_GET_ENDPOINTS = {
        "/api/v1/health", "/actuator/health", "/actuator/health/**", "/api/v1/settings/public"
    };

    public static final String[] PUBLIC_AUTH_POST_ENDPOINTS = {
        "/api/v1/auth/login",
        "/api/v1/auth/register",
        "/api/v1/auth/refresh",
        "/api/v1/auth/logout",
        "/api/v1/auth/forgot-password",
        "/api/v1/auth/reset-password",
        "/api/v1/auth/bff/**",
        "/api/v1/verification/otp/**"
    };

    public static final String[] CSRF_IGNORED_ENDPOINTS = {
        "/api/v1/auth/login",
        "/api/v1/auth/register",
        "/api/v1/auth/forgot-password",
        "/api/v1/auth/reset-password",
        "/api/v1/auth/bff/**",
        "/api/v1/verification/otp/**"
    };

    public static final String[] SWAGGER_ENDPOINTS = {
        "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html"
    };

    private SecurityEndpointConstants() {}
}
