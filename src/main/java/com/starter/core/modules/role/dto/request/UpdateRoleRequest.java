package com.starter.core.modules.role.dto.request;

import jakarta.validation.constraints.Size;
import java.util.Set;

public record UpdateRoleRequest(
        @Size(min = 2, max = 80) String name,
        @Size(max = 255) String description,
        Boolean active,
        Set<String> permissionIds) {}
