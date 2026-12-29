package com.starter.core.modules.role.controller;

import com.starter.core.common.constants.ApiConstants;
import com.starter.core.common.response.ApiResponse;
import com.starter.core.modules.role.dto.request.AssignPermissionsRequest;
import com.starter.core.modules.role.dto.request.CreateRoleRequest;
import com.starter.core.modules.role.dto.request.UpdateRoleRequest;
import com.starter.core.modules.role.dto.response.RoleResponse;
import com.starter.core.modules.role.service.RoleService;
import com.starter.core.security.principal.AuthenticatedUser;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiConstants.ROUTE_ROLES)
@RequiredArgsConstructor
public class RoleController {

    private final RoleService roleService;

    @GetMapping
    @PreAuthorize("hasAuthority('roles.read')")
    public ResponseEntity<ApiResponse<List<RoleResponse>>> listRoles() {
        return ResponseEntity.ok(ApiResponse.ok(roleService.listRoles()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('roles.read')")
    public ResponseEntity<ApiResponse<RoleResponse>> getRoleById(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(roleService.getById(id)));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('roles.create')")
    public ResponseEntity<ApiResponse<RoleResponse>> createRole(
            @Valid @RequestBody CreateRoleRequest request,
            @AuthenticationPrincipal AuthenticatedUser actor) {
        RoleResponse created = roleService.createRole(request, actor);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Role created successfully"));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAuthority('roles.update')")
    public ResponseEntity<ApiResponse<RoleResponse>> updateRole(
            @PathVariable String id,
            @Valid @RequestBody UpdateRoleRequest request,
            @AuthenticationPrincipal AuthenticatedUser actor) {
        return ResponseEntity.ok(
                ApiResponse.ok(
                        roleService.updateRole(id, request, actor), "Role updated successfully"));
    }

    @PutMapping("/{id}/permissions")
    @PreAuthorize("hasAuthority('roles.assign-permission')")
    public ResponseEntity<ApiResponse<RoleResponse>> assignPermissions(
            @PathVariable String id,
            @Valid @RequestBody AssignPermissionsRequest request,
            @AuthenticationPrincipal AuthenticatedUser actor) {
        return ResponseEntity.ok(
                ApiResponse.ok(
                        roleService.assignPermissions(id, request.permissionIds(), actor),
                        "Permissions assigned successfully"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('roles.delete')")
    public ResponseEntity<ApiResponse<Void>> deleteRole(@PathVariable String id) {
        roleService.deleteRole(id);
        return ResponseEntity.ok(ApiResponse.ok(null, "Role deleted successfully"));
    }
}
