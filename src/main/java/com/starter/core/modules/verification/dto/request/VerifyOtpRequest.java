package com.starter.core.modules.verification.dto.request;

import com.starter.core.modules.verification.enums.VerificationPurpose;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record VerifyOtpRequest(
        @NotBlank @Size(max = 255) String target,
        @NotNull VerificationPurpose purpose,
        @NotBlank @Pattern(regexp = "^\\d{6}$", message = "OTP must be a 6-digit code")
                String code) {}
