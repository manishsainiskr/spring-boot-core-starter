package com.starter.core.modules.role.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.Set;

public record AssignPermissionsRequest(@NotNull Set<String> permissionIds) {}
