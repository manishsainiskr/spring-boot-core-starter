package com.starter.core.modules.settings.dto.response;

import java.time.Instant;

public record SettingResponse(
        String id,
        String key,
        String value,
        String description,
        boolean isPublic,
        Instant updatedAt) {}
