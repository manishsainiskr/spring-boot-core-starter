package com.starter.core.modules.auth.dto.request;

import jakarta.validation.constraints.NotBlank;

public record BffRefreshRequest(@NotBlank String refreshToken) {}
