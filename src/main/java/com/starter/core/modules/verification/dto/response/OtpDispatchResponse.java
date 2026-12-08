package com.starter.core.modules.verification.dto.response;

public record OtpDispatchResponse(
        String message, long expiresInSeconds, long resendCooldownSeconds) {}
