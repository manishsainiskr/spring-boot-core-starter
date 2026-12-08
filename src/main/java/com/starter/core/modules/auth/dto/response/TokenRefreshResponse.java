package com.starter.core.modules.auth.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record TokenRefreshResponse(
        String accessToken, String refreshToken, long expiresInSeconds) {}
