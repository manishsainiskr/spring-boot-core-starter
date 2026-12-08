package com.starter.core.modules.permission.service;

import com.starter.core.modules.permission.dto.response.PermissionResponse;
import com.starter.core.modules.permission.entity.Permission;
import com.starter.core.modules.permission.repository.PermissionRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PermissionService {

    private final PermissionRepository permissionRepository;

    public List<PermissionResponse> listActivePermissions() {
        return permissionRepository.findByActiveTrue().stream().map(this::toResponse).toList();
    }

    private PermissionResponse toResponse(Permission permission) {
        return new PermissionResponse(
                permission.getId(),
                permission.getCode(),
                permission.getName(),
                permission.getDescription(),
                permission.getModule(),
                permission.getAction(),
                permission.isActive());
    }
}
