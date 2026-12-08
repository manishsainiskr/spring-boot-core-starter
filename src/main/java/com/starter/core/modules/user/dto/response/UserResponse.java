package com.starter.core.modules.user.dto.response;

import com.starter.core.modules.user.enums.UserStatus;
import java.time.Instant;
import java.util.Set;

public record UserResponse(
        String id,
        String firstName,
        String lastName,
        String displayName,
        String email,
        String mobileNumber,
        String avatarFileId,
        Set<String> roleIds,
        UserStatus status,
        boolean emailVerified,
        boolean mobileVerified,
        Instant lastLoginAt,
        Instant createdAt,
        Instant updatedAt) {}
