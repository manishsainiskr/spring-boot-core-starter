package com.starter.core.security.config;

import com.starter.core.config.SecurityProperties;
import com.starter.core.modules.permission.entity.Permission;
import com.starter.core.modules.permission.repository.PermissionRepository;
import com.starter.core.modules.role.entity.Role;
import com.starter.core.modules.role.repository.RoleRepository;
import com.starter.core.modules.user.entity.User;
import com.starter.core.modules.user.enums.UserStatus;
import com.starter.core.modules.user.repository.UserRepository;
import com.starter.core.security.authorization.PermissionEvaluationService;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Seeds baseline RBAC permissions and SUPER_ADMIN role idempotently, and creates an initial
 * administrator account only when explicitly enabled with a configured password.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "app.mongo",
        name = "migrations-enabled",
        havingValue = "true",
        matchIfMissing = true)
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final List<String> CORE_PERMISSIONS =
            List.of(
                    "dashboard.view",
                    "users.read",
                    "users.create",
                    "users.update",
                    "users.delete",
                    "users.assign-role",
                    "users.export",
                    "roles.read",
                    "roles.create",
                    "roles.update",
                    "roles.delete",
                    "roles.assign-permission",
                    "roles.manage",
                    "permissions.read",
                    "audit-logs.read",
                    "settings.manage",
                    "files.read",
                    "files.upload",
                    "files.delete");

    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecurityProperties securityProperties;

    @Override
    public void run(ApplicationArguments args) {
        Set<String> allPermissionIds = new LinkedHashSet<>();
        for (String code : CORE_PERMISSIONS) {
            Permission perm =
                    permissionRepository
                            .findByCode(code)
                            .orElseGet(
                                    () -> {
                                        Permission p = new Permission();
                                        p.setCode(code);
                                        String[] parts = code.split("\\.", 2);
                                        p.setModule(parts[0]);
                                        p.setAction(parts.length > 1 ? parts[1] : "access");
                                        p.setName(code);
                                        p.setActive(true);
                                        return permissionRepository.save(p);
                                    });
            allPermissionIds.add(perm.getId());
        }

        Role superAdminRole =
                roleRepository
                        .findByCode(PermissionEvaluationService.SUPER_ADMIN_ROLE_CODE)
                        .orElseGet(
                                () -> {
                                    Role r = new Role();
                                    r.setCode(PermissionEvaluationService.SUPER_ADMIN_ROLE_CODE);
                                    r.setName("Super Administrator");
                                    r.setDescription("System administrator with full permissions");
                                    r.setSystemRole(true);
                                    r.setActive(true);
                                    r.setPermissionIds(allPermissionIds);
                                    return roleRepository.save(r);
                                });

        SecurityProperties.BootstrapAdmin adminCfg = securityProperties.getBootstrapAdmin();
        if (!adminCfg.isEnabled()) {
            return;
        }
        if (!StringUtils.hasText(adminCfg.getEmail())
                || !StringUtils.hasText(adminCfg.getPassword())) {
            throw new IllegalStateException(
                    "Bootstrap admin is enabled but email or password is not configured.");
        }

        String normalizedEmail = adminCfg.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByNormalizedEmailAndDeletedFalse(normalizedEmail)) {
            return;
        }

        User admin = new User();
        admin.setEmail(adminCfg.getEmail().trim());
        admin.setNormalizedEmail(normalizedEmail);
        admin.setFirstName(adminCfg.getFirstName());
        admin.setLastName(adminCfg.getLastName());
        admin.setDisplayName((adminCfg.getFirstName() + " " + adminCfg.getLastName()).trim());
        admin.setPasswordHash(passwordEncoder.encode(adminCfg.getPassword()));
        admin.setRoleIds(Set.of(superAdminRole.getId()));
        admin.setStatus(UserStatus.ACTIVE);
        admin.setEmailVerified(true);
        userRepository.save(admin);
        log.info("Bootstrapped initial administrator account: {}", normalizedEmail);
    }
}
