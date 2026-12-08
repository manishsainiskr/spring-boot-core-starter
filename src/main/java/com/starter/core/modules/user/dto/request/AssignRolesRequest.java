package com.starter.core.modules.user.dto.request;

import com.starter.core.modules.user.enums.UserStatus;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.Set;

public record AssignRolesRequest(@NotEmpty Set<String> roleIds) {
    public record StatusChangeRequest(@NotNull UserStatus status) {}
}
