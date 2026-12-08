package com.starter.core.modules;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.starter.core.common.exception.BusinessException;
import com.starter.core.common.exception.ForbiddenException;
import com.starter.core.common.exception.RateLimitExceededException;
import com.starter.core.common.pagination.PageResponse;
import com.starter.core.config.AppProperties;
import com.starter.core.config.SecurityProperties;
import com.starter.core.modules.permission.entity.Permission;
import com.starter.core.modules.permission.repository.PermissionRepository;
import com.starter.core.modules.role.dto.request.CreateRoleRequest;
import com.starter.core.modules.role.entity.Role;
import com.starter.core.modules.role.mapper.RoleMapper;
import com.starter.core.modules.role.repository.RoleRepository;
import com.starter.core.modules.role.service.RoleService;
import com.starter.core.modules.session.service.SessionService;
import com.starter.core.modules.user.dto.request.UserSearchRequest;
import com.starter.core.modules.user.dto.response.UserResponse;
import com.starter.core.modules.user.entity.User;
import com.starter.core.modules.user.enums.UserStatus;
import com.starter.core.modules.user.mapper.UserMapper;
import com.starter.core.modules.user.repository.UserRepository;
import com.starter.core.modules.user.service.UserService;
import com.starter.core.modules.verification.controller.VerificationController;
import com.starter.core.modules.verification.entity.VerificationToken;
import com.starter.core.modules.verification.enums.VerificationPurpose;
import com.starter.core.modules.verification.service.OtpHasher;
import com.starter.core.modules.verification.service.VerificationService;
import com.starter.core.modules.verification.service.VerificationStore;
import com.starter.core.security.authorization.PermissionEvaluationService;
import com.starter.core.security.principal.AuthenticatedUser;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class Phase3UserRoleVerificationTest {

    @Test
    void userSearchReturnsPaginatedResults() {
        UserRepository userRepository = mock(UserRepository.class);
        UserMapper userMapper = mock(UserMapper.class);
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        AppProperties appProperties = new AppProperties();

        UserService userService =
                new UserService(
                        userRepository,
                        userMapper,
                        mongoTemplate,
                        mock(PasswordEncoder.class),
                        mock(PermissionEvaluationService.class),
                        mock(SessionService.class),
                        appProperties);

        User user = new User();
        user.setId("u1");
        user.setEmail("alice@example.com");
        user.setStatus(UserStatus.ACTIVE);

        UserResponse dto =
                new UserResponse(
                        "u1",
                        "Alice",
                        "Smith",
                        "Alice Smith",
                        "alice@example.com",
                        null,
                        null,
                        Set.of("r1"),
                        UserStatus.ACTIVE,
                        true,
                        false,
                        null,
                        Instant.now(),
                        Instant.now());

        when(mongoTemplate.find(any(Query.class), eq(User.class))).thenReturn(List.of(user));
        when(mongoTemplate.count(any(Query.class), eq(User.class))).thenReturn(1L);
        when(userMapper.toResponse(user)).thenReturn(dto);

        UserSearchRequest req = new UserSearchRequest();
        req.setSearch("alice+test");
        req.setStatus(UserStatus.ACTIVE);
        req.setPage(0);
        req.setSize(10);

        PageResponse<UserResponse> page = userService.searchUsers(req);
        assertThat(page.totalElements()).isEqualTo(1L);
        assertThat(page.content()).hasSize(1);
        assertThat(page.content().getFirst().email()).isEqualTo("alice@example.com");
    }

    @Test
    void roleServiceBlocksSystemRoleDeletionAndPrivilegeEscalation() {
        RoleRepository roleRepository = mock(RoleRepository.class);
        PermissionRepository permissionRepository = mock(PermissionRepository.class);
        UserRepository userRepository = mock(UserRepository.class);
        RoleMapper roleMapper = mock(RoleMapper.class);

        RoleService roleService =
                new RoleService(roleRepository, permissionRepository, userRepository, roleMapper);

        Role systemRole = new Role();
        systemRole.setId("r-admin");
        systemRole.setCode("SUPER_ADMIN");
        systemRole.setSystemRole(true);

        when(roleRepository.findById("r-admin")).thenReturn(Optional.of(systemRole));
        assertThatThrownBy(() -> roleService.deleteRole("r-admin"))
                .isInstanceOf(BusinessException.class);

        Permission restrictedPerm = new Permission();
        restrictedPerm.setId("p-settings");
        restrictedPerm.setCode("settings.manage");
        restrictedPerm.setActive(true);

        when(roleRepository.findByCode("MANAGER")).thenReturn(Optional.empty());
        when(permissionRepository.findByIdInAndActiveTrue(Set.of("p-settings")))
                .thenReturn(List.of(restrictedPerm));

        AuthenticatedUser limitedActor =
                new AuthenticatedUser(
                        "u2",
                        "s2",
                        "mgr@example.com",
                        "Manager",
                        List.of("MANAGER"),
                        List.of("users.read"),
                        null);

        CreateRoleRequest createReq =
                new CreateRoleRequest("Manager", "MANAGER", "Desc", Set.of("p-settings"));
        assertThatThrownBy(() -> roleService.createRole(createReq, limitedActor))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void otpVerificationEnforcesCooldownAttemptLimitsAndReplayPrevention() {
        SecurityProperties securityProperties = new SecurityProperties();
        securityProperties.getOtp().setHmacSecret("test-otp-hmac-secret-key-32-chars");
        securityProperties.getOtp().setMaxAttempts(2);
        securityProperties.getOtp().setResendCooldownSeconds(60);

        OtpHasher otpHasher = new OtpHasher(securityProperties);
        VerificationStore store = mock(VerificationStore.class);
        VerificationService service = new VerificationService(store, otpHasher, securityProperties);

        when(store.findLatestActive("user@example.com", VerificationPurpose.EMAIL_VERIFICATION))
                .thenReturn(Optional.empty());
        when(store.save(any(VerificationToken.class))).thenAnswer(inv -> inv.getArgument(0));

        VerificationService.IssuedOtp issued =
                service.issueOtp("User@Example.com", VerificationPurpose.EMAIL_VERIFICATION);
        assertThat(issued.rawOtp()).matches("^\\d{6}$");

        VerificationToken active = new VerificationToken();
        active.setId("vt-1");
        active.setTarget("user@example.com");
        active.setPurpose(VerificationPurpose.EMAIL_VERIFICATION);
        active.setOtpHash(
                otpHasher.hash(
                        "user@example.com",
                        VerificationPurpose.EMAIL_VERIFICATION.name(),
                        issued.rawOtp()));
        active.setExpiresAt(Instant.now().plusSeconds(300));
        active.setResendAvailableAt(Instant.now().plusSeconds(60));
        active.setAttempts(0);
        active.setMaxAttempts(2);

        when(store.findLatestActive("user@example.com", VerificationPurpose.EMAIL_VERIFICATION))
                .thenReturn(Optional.of(active));

        assertThatThrownBy(
                        () ->
                                service.issueOtp(
                                        "user@example.com", VerificationPurpose.EMAIL_VERIFICATION))
                .isInstanceOf(RateLimitExceededException.class);

        assertThatThrownBy(
                        () ->
                                service.verifyOtp(
                                        "user@example.com",
                                        VerificationPurpose.EMAIL_VERIFICATION,
                                        "000000"))
                .isInstanceOf(BusinessException.class);
        verify(store).incrementAttempts("vt-1");

        when(store.consumeAtomically(eq("vt-1"), any(Instant.class))).thenReturn(true, false);
        service.verifyOtp(
                "user@example.com", VerificationPurpose.EMAIL_VERIFICATION, issued.rawOtp());

        assertThatThrownBy(
                        () ->
                                service.verifyOtp(
                                        "user@example.com",
                                        VerificationPurpose.EMAIL_VERIFICATION,
                                        issued.rawOtp()))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void verificationControllerReturnsGenericResponseWithoutExposingOtp() throws Exception {
        VerificationService verificationService = mock(VerificationService.class);
        when(verificationService.issueOtp("user@example.com", VerificationPurpose.PASSWORD_RESET))
                .thenReturn(
                        new VerificationService.IssuedOtp(
                                "user@example.com",
                                VerificationPurpose.PASSWORD_RESET,
                                "123456",
                                300L,
                                60L));

        MockMvc mockMvc =
                MockMvcBuilders.standaloneSetup(new VerificationController(verificationService))
                        .build();

        mockMvc.perform(
                        post("/api/v1/verification/otp/request")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"target":"user@example.com","purpose":"PASSWORD_RESET"}
                                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.rawOtp").doesNotExist())
                .andExpect(jsonPath("$.data.expiresInSeconds").value(300));
    }
}
