package com.starter.core.modules.auth.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record AuthUserResponse(
        String id,
        String email,
        String name,
        String avatarUrl,
        List<String> roles,
        List<String> permissions,
        String tenantId) {}
