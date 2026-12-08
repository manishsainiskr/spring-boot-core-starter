package com.starter.core.modules.auth.dto.response;

import java.time.Instant;

public record SessionSummaryResponse(
        String id,
        String deviceName,
        String ipAddress,
        String status,
        Instant createdAt,
        Instant lastUsedAt,
        Instant expiresAt,
        boolean current) {}
