package com.starter.core.modules.settings.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpsertSettingRequest(
        @NotBlank @Size(max = 2000) String value,
        @Size(max = 500) String description,
        boolean isPublic) {}
