package com.starter.core.security.config;

import com.starter.core.common.constants.ApiConstants;

/** Centralized security route matchers for public access, CSRF exemptions, and Swagger UI. */
public final class SecurityEndpointConstants {

    public static final String[] PUBLIC_GET_ENDPOINTS = {
        ApiConstants.ROUTE_HEALTH,
        "/actuator/health",
        "/actuator/health/**",
        ApiConstants.ROUTE_SETTINGS + "/public"
    };

    public static final String[] PUBLIC_AUTH_POST_ENDPOINTS = {
        ApiConstants.ROUTE_AUTH + "/login",
        ApiConstants.ROUTE_AUTH + "/register",
        ApiConstants.ROUTE_AUTH + "/refresh",
        ApiConstants.ROUTE_AUTH + "/logout",
        ApiConstants.ROUTE_AUTH + "/forgot-password",
        ApiConstants.ROUTE_AUTH + "/reset-password",
        ApiConstants.ROUTE_AUTH_BFF + "/**",
        ApiConstants.ROUTE_VERIFICATION_OTP + "/**"
    };

    public static final String[] CSRF_IGNORED_ENDPOINTS = {
        ApiConstants.ROUTE_AUTH + "/login",
        ApiConstants.ROUTE_AUTH + "/register",
        ApiConstants.ROUTE_AUTH + "/forgot-password",
        ApiConstants.ROUTE_AUTH + "/reset-password",
        ApiConstants.ROUTE_AUTH_BFF + "/**",
        ApiConstants.ROUTE_VERIFICATION_OTP + "/**"
    };

    public static final String[] SWAGGER_ENDPOINTS = {
        "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html"
    };

    private SecurityEndpointConstants() {}
}
