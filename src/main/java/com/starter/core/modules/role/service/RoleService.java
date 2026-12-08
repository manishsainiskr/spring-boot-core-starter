package com.starter.core.modules.role.service;

import com.starter.core.common.exception.BusinessException;
import com.starter.core.common.exception.DuplicateResourceException;
import com.starter.core.common.exception.ForbiddenException;
import com.starter.core.common.exception.ResourceNotFoundException;
import com.starter.core.modules.permission.entity.Permission;
import com.starter.core.modules.permission.repository.PermissionRepository;
import com.starter.core.modules.role.dto.request.CreateRoleRequest;
import com.starter.core.modules.role.dto.request.UpdateRoleRequest;
import com.starter.core.modules.role.dto.response.RoleResponse;
import com.starter.core.modules.role.entity.Role;
import com.starter.core.modules.role.mapper.RoleMapper;
import com.starter.core.modules.role.repository.RoleRepository;
import com.starter.core.modules.user.repository.UserRepository;
import com.starter.core.security.authorization.PermissionEvaluationService;
import com.starter.core.security.principal.AuthenticatedUser;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RoleService {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final UserRepository userRepository;
    private final RoleMapper roleMapper;

    public List<RoleResponse> listRoles() {
        return roleRepository.findAll().stream().map(roleMapper::toResponse).toList();
    }

    public RoleResponse getById(String id) {
        return roleMapper.toResponse(findRole(id));
    }

    public RoleResponse createRole(CreateRoleRequest request, AuthenticatedUser actor) {
        String normalizedCode = request.code().trim().toUpperCase(Locale.ROOT);
        if (roleRepository.findByCode(normalizedCode).isPresent()) {
            throw new DuplicateResourceException("A role with this code already exists.");
        }

        Set<String> permissionIds =
                request.permissionIds() != null
                        ? new LinkedHashSet<>(request.permissionIds())
                        : new LinkedHashSet<>();
        validatePermissionScope(permissionIds, actor);

        Role role = new Role();
        role.setName(request.name().trim());
        role.setCode(normalizedCode);
        role.setDescription(request.description() != null ? request.description().trim() : null);
        role.setPermissionIds(permissionIds);
        role.setSystemRole(false);
        role.setActive(true);

        return roleMapper.toResponse(roleRepository.save(role));
    }

    public RoleResponse updateRole(String id, UpdateRoleRequest request, AuthenticatedUser actor) {
        Role role = findRole(id);
        if (role.isSystemRole() && Boolean.FALSE.equals(request.active())) {
            throw new BusinessException("System roles cannot be deactivated.");
        }

        if (request.name() != null) {
            role.setName(request.name().trim());
        }
        if (request.description() != null) {
            role.setDescription(request.description().trim());
        }
        if (request.active() != null) {
            role.setActive(request.active());
        }
        if (request.permissionIds() != null) {
            Set<String> nextPermissionIds = new LinkedHashSet<>(request.permissionIds());
            validatePermissionScope(nextPermissionIds, actor);
            role.setPermissionIds(nextPermissionIds);
        }

        return roleMapper.toResponse(roleRepository.save(role));
    }

    public RoleResponse assignPermissions(
            String id, Set<String> permissionIds, AuthenticatedUser actor) {
        Role role = findRole(id);
        Set<String> nextPermissionIds = new LinkedHashSet<>(permissionIds);
        validatePermissionScope(nextPermissionIds, actor);
        role.setPermissionIds(nextPermissionIds);
        return roleMapper.toResponse(roleRepository.save(role));
    }

    public void deleteRole(String id) {
        Role role = findRole(id);
        if (role.isSystemRole()) {
            throw new BusinessException("System roles cannot be deleted.");
        }
        long assignedUsers = userRepository.countByRoleIdsContainingAndDeletedFalse(role.getId());
        if (assignedUsers > 0) {
            throw new BusinessException(
                    "Cannot delete role because it is still assigned to active users.");
        }
        roleRepository.delete(role);
    }

    private Role findRole(String id) {
        return roleRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Role", id));
    }

    private void validatePermissionScope(
            Collection<String> permissionIds, AuthenticatedUser actor) {
        if (permissionIds == null || permissionIds.isEmpty()) {
            return;
        }
        List<Permission> found = permissionRepository.findByIdInAndActiveTrue(permissionIds);
        if (found.size() != new LinkedHashSet<>(permissionIds).size()) {
            throw new BusinessException(
                    "One or more requested permissions do not exist or are inactive.");
        }
        if (actor.getRoles().contains(PermissionEvaluationService.SUPER_ADMIN_ROLE_CODE)) {
            return;
        }
        List<String> requestedCodes = found.stream().map(Permission::getCode).toList();
        if (!actor.getPermissions().containsAll(requestedCodes)) {
            throw new ForbiddenException(
                    "Cannot assign permissions outside your administrative scope.");
        }
    }
}
