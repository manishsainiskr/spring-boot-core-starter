package com.starter.core.security.authorization;

import com.starter.core.common.exception.BusinessException;
import com.starter.core.common.exception.ForbiddenException;
import com.starter.core.modules.permission.entity.Permission;
import com.starter.core.modules.permission.repository.PermissionRepository;
import com.starter.core.modules.role.entity.Role;
import com.starter.core.modules.role.repository.RoleRepository;
import com.starter.core.modules.user.entity.User;
import com.starter.core.modules.user.repository.UserRepository;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PermissionEvaluationService {

    public static final String SUPER_ADMIN_ROLE_CODE = "SUPER_ADMIN";

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final UserRepository userRepository;

    public ResolvedAuthorities resolveAuthorities(User user) {
        if (user.getRoleIds() == null || user.getRoleIds().isEmpty()) {
            return new ResolvedAuthorities(List.of(), List.of());
        }

        List<Role> activeRoles = roleRepository.findByIdInAndActiveTrue(user.getRoleIds());
        List<String> roleCodes = activeRoles.stream().map(Role::getCode).distinct().toList();

        Set<String> permissionIds = new LinkedHashSet<>();
        for (Role role : activeRoles) {
            if (role.getPermissionIds() != null) {
                permissionIds.addAll(role.getPermissionIds());
            }
        }

        if (permissionIds.isEmpty()) {
            return new ResolvedAuthorities(roleCodes, List.of());
        }

        List<String> permissionCodes =
                permissionRepository.findByIdInAndActiveTrue(permissionIds).stream()
                        .map(Permission::getCode)
                        .distinct()
                        .toList();

        return new ResolvedAuthorities(roleCodes, permissionCodes);
    }

    /**
     * Prevents privilege escalation: an actor can only assign roles whose permissions are a subset
     * of the actor's own permissions, unless the actor holds SUPER_ADMIN.
     */
    public void validateRoleAssignmentScope(
            Collection<String> actorRoles,
            Collection<String> actorPermissions,
            Collection<String> targetRoleIds) {
        if (actorRoles.contains(SUPER_ADMIN_ROLE_CODE)) {
            return;
        }
        List<Role> targetRoles = roleRepository.findByIdInAndActiveTrue(targetRoleIds);
        Set<String> requiredPermIds = new LinkedHashSet<>();
        for (Role role : targetRoles) {
            if (role.getPermissionIds() != null) {
                requiredPermIds.addAll(role.getPermissionIds());
            }
        }
        Set<String> requiredPermCodes =
                new LinkedHashSet<>(
                        permissionRepository.findByIdInAndActiveTrue(requiredPermIds).stream()
                                .map(Permission::getCode)
                                .toList());
        if (!actorPermissions.containsAll(requiredPermCodes)) {
            throw new ForbiddenException(
                    "Cannot assign roles containing permissions outside your administrative scope.");
        }
    }

    /** Prevents removing the SUPER_ADMIN role from the last active system administrator. */
    public void ensureNotRemovingLastSystemAdmin(User targetUser, Collection<String> nextRoleIds) {
        Role superAdminRole = roleRepository.findByCode(SUPER_ADMIN_ROLE_CODE).orElse(null);
        if (superAdminRole == null) {
            return;
        }
        boolean currentlyHasAdmin =
                targetUser.getRoleIds() != null
                        && targetUser.getRoleIds().contains(superAdminRole.getId());
        boolean willKeepAdmin = nextRoleIds != null && nextRoleIds.contains(superAdminRole.getId());

        if (currentlyHasAdmin && !willKeepAdmin) {
            long adminCount =
                    userRepository.countByRoleIdsContainingAndDeletedFalse(superAdminRole.getId());
            if (adminCount <= 1) {
                throw new BusinessException(
                        "Cannot remove the last active system administrator role.");
            }
        }
    }

    public record ResolvedAuthorities(List<String> roles, List<String> permissions) {}
}
