package com.starter.core.modules.user.dto.request;

import jakarta.validation.constraints.Size;

public record UpdateUserRequest(
        @Size(min = 1, max = 80) String firstName,
        @Size(max = 80) String lastName,
        @Size(max = 120) String displayName,
        @Size(max = 25) String mobileNumber) {}
