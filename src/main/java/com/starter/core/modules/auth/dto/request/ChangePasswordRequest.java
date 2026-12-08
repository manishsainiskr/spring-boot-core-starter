package com.starter.core.modules.auth.dto.request;

import com.starter.core.common.validation.ValidPassword;
import jakarta.validation.constraints.NotBlank;

public record ChangePasswordRequest(
        @NotBlank String currentPassword, @NotBlank @ValidPassword String newPassword) {}
