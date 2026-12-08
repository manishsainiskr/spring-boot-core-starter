package com.starter.core.modules.role.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Set;

public record CreateRoleRequest(
        @NotBlank @Size(min = 2, max = 80) String name,
        @NotBlank
                @Size(min = 2, max = 50)
                @Pattern(
                        regexp = "^[A-Z][A-Z0-9_]*$",
                        message = "Role code must be uppercase alphanumeric with underscores")
                String code,
        @Size(max = 255) String description,
        Set<String> permissionIds) {}
