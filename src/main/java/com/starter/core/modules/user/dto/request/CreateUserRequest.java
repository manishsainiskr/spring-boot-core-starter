package com.starter.core.modules.user.dto.request;

import com.starter.core.common.validation.ValidPassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Set;

public record CreateUserRequest(
        @NotBlank @Size(max = 80) String firstName,
        @Size(max = 80) String lastName,
        @NotBlank @Email String email,
        @Size(max = 25) String mobileNumber,
        @NotBlank @ValidPassword String password,
        Set<String> roleIds) {}
