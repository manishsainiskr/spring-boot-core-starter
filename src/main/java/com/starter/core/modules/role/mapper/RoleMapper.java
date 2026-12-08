package com.starter.core.modules.role.mapper;

import com.starter.core.modules.role.dto.response.RoleResponse;
import com.starter.core.modules.role.entity.Role;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface RoleMapper {
    RoleResponse toResponse(Role role);
}
