package com.starter.core.modules.permission.dto.response;

public record PermissionResponse(
        String id,
        String code,
        String name,
        String description,
        String module,
        String action,
        boolean active) {}
