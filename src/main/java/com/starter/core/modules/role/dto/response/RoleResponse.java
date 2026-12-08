package com.starter.core.modules.role.dto.response;

import java.time.Instant;
import java.util.Set;

public record RoleResponse(
        String id,
        String name,
        String code,
        String description,
        Set<String> permissionIds,
        boolean systemRole,
        boolean active,
        Instant createdAt,
        Instant updatedAt) {}
