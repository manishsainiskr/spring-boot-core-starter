package com.starter.core.modules.verification.dto.request;

import com.starter.core.modules.verification.enums.VerificationPurpose;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RequestOtpRequest(
        @NotBlank @Size(max = 255) String target, @NotNull VerificationPurpose purpose) {}
