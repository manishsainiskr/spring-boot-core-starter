package com.starter.core.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.starter.core.common.exception.DuplicateResourceException;
import com.starter.core.common.exception.ForbiddenException;
import com.starter.core.common.exception.UnauthorizedException;
import com.starter.core.config.FeatureFlagsProperties;
import com.starter.core.config.SecurityProperties;
import com.starter.core.modules.auth.dto.request.ChangePasswordRequest;
import com.starter.core.modules.auth.dto.request.LoginRequest;
import com.starter.core.modules.auth.dto.request.RegisterRequest;
import com.starter.core.modules.auth.service.AuthService;
import com.starter.core.modules.permission.entity.Permission;
import com.starter.core.modules.permission.repository.PermissionRepository;
import com.starter.core.modules.role.entity.Role;
import com.starter.core.modules.role.repository.RoleRepository;
import com.starter.core.modules.session.entity.AuthSession;
import com.starter.core.modules.session.enums.SessionStatus;
import com.starter.core.modules.session.repository.AuthSessionRepository;
import com.starter.core.modules.session.service.SessionService;
import com.starter.core.modules.user.entity.User;
import com.starter.core.modules.user.enums.UserStatus;
import com.starter.core.modules.user.repository.UserRepository;
import com.starter.core.security.authorization.PermissionEvaluationService;
import com.starter.core.security.config.AdminBootstrapRunner;
import com.starter.core.security.filter.JwtAuthenticationFilter;
import com.starter.core.security.handler.CustomAccessDeniedHandler;
import com.starter.core.security.handler.CustomAuthenticationEntryPoint;
import com.starter.core.security.jwt.JwtService;
import com.starter.core.security.principal.AuthenticatedUser;
import jakarta.servlet.FilterChain;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class Phase8SecurityCoverageTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void authServiceHandlesLoginRegisterRefreshLogoutAndChangePassword() {
        UserRepository userRepo = mock(UserRepository.class);
        PasswordEncoder encoder = new BCryptPasswordEncoder();
        PermissionEvaluationService permEval = mock(PermissionEvaluationService.class);
        SessionService sessionService = mock(SessionService.class);
        SecurityProperties secProps = new SecurityProperties();
        secProps.getJwt()
                .setHmacSecret(
                        "test-only-64-byte-signing-secret-key-for-unit-and-mockmvc-tests-1234");
        JwtService jwtService = new JwtService(secProps);
        FeatureFlagsProperties flags = new FeatureFlagsProperties();

        AuthService authService =
                new AuthService(
                        userRepo,
                        encoder,
                        permEval,
                        sessionService,
                        jwtService,
                        secProps,
                        flags,
                        mock(MongoTemplate.class));

        User activeUser = new User();
        activeUser.setId("u1");
        activeUser.setEmail("user@example.com");
        activeUser.setNormalizedEmail("user@example.com");
        activeUser.setFirstName("Jane");
        activeUser.setLastName("Doe");
        activeUser.setDisplayName("Jane Doe");
        activeUser.setPasswordHash(encoder.encode("OldPass123!"));
        activeUser.setStatus(UserStatus.ACTIVE);

        when(userRepo.findByNormalizedEmailAndDeletedFalse("user@example.com"))
                .thenReturn(Optional.of(activeUser));
        when(userRepo.save(any(User.class)))
                .thenAnswer(
                        inv -> {
                            User saved = inv.getArgument(0);
                            if (saved.getId() == null) {
                                saved.setId("u1");
                            }
                            return saved;
                        });
        when(permEval.resolveAuthorities(any()))
                .thenReturn(
                        new PermissionEvaluationService.ResolvedAuthorities(
                                List.of("USER"), List.of("dashboard.view")));

        AuthSession session = new AuthSession();
        session.setId("s1");
        session.setUserId("u1");
        when(sessionService.createSession(eq("u1"), any(), any(), any()))
                .thenReturn(new SessionService.CreatedSession(session, "raw-rt"));

        AuthService.AuthIssueResult loginResult =
                authService.login(
                        new LoginRequest("user@example.com", "OldPass123!", false),
                        "Web",
                        "UA",
                        "127.0.0.1");
        assertThat(loginResult.accessToken()).isNotBlank();
        assertThat(loginResult.rawRefreshToken()).isEqualTo("raw-rt");

        assertThatThrownBy(
                        () ->
                                authService.login(
                                        new LoginRequest("user@example.com", "WrongPass!", false),
                                        "Web",
                                        "UA",
                                        "127.0.0.1"))
                .isInstanceOf(UnauthorizedException.class);

        activeUser.setStatus(UserStatus.SUSPENDED);
        assertThatThrownBy(
                        () ->
                                authService.login(
                                        new LoginRequest("user@example.com", "OldPass123!", false),
                                        "Web",
                                        "UA",
                                        "127.0.0.1"))
                .isInstanceOf(ForbiddenException.class);
        activeUser.setStatus(UserStatus.ACTIVE);

        when(userRepo.existsByNormalizedEmailAndDeletedFalse("new@example.com")).thenReturn(false);
        AuthService.AuthIssueResult regResult =
                authService.register(
                        new RegisterRequest("New User", "new@example.com", "NewPass123!"),
                        "Web",
                        "UA",
                        "127.0.0.1");
        assertThat(regResult.accessToken()).isNotBlank();

        when(userRepo.existsByNormalizedEmailAndDeletedFalse("dup@example.com")).thenReturn(true);
        assertThatThrownBy(
                        () ->
                                authService.register(
                                        new RegisterRequest(
                                                "Dup User", "dup@example.com", "NewPass123!"),
                                        "Web",
                                        "UA",
                                        "127.0.0.1"))
                .isInstanceOf(DuplicateResourceException.class);

        flags.setRegistration(false);
        assertThatThrownBy(
                        () ->
                                authService.register(
                                        new RegisterRequest(
                                                "Off User", "off@example.com", "NewPass123!"),
                                        "Web",
                                        "UA",
                                        "127.0.0.1"))
                .isInstanceOf(ForbiddenException.class);

        when(sessionService.rotateRefreshToken("raw-rt", "127.0.0.1"))
                .thenReturn(new SessionService.CreatedSession(session, "new-rt"));
        assertThat(authService.refresh("raw-rt", "127.0.0.1").rawRefreshToken())
                .isEqualTo("new-rt");

        AuthenticatedUser principal =
                new AuthenticatedUser(
                        "u1", "s1", "user@example.com", "Jane Doe", List.of(), List.of(), null);
        authService.logout("raw-rt", principal);
        verify(sessionService).revokeByRefreshToken("raw-rt", "USER_LOGOUT");

        authService.logout(null, principal);
        verify(sessionService).revokeSession("s1", "USER_LOGOUT");

        authService.logoutAll(principal);
        verify(sessionService).revokeAllUserSessions("u1", "USER_LOGOUT_ALL");

        when(userRepo.findByIdAndDeletedFalse("u1")).thenReturn(Optional.of(activeUser));
        assertThatThrownBy(
                        () ->
                                authService.changePassword(
                                        principal,
                                        new ChangePasswordRequest("WrongOld!", "BrandNew123!")))
                .isInstanceOf(UnauthorizedException.class);

        authService.changePassword(
                principal, new ChangePasswordRequest("OldPass123!", "BrandNew123!"));
        verify(sessionService).revokeAllUserSessions("u1", "PASSWORD_CHANGED");
    }

    @Test
    void sessionServiceEnforcesReplayDetectionAndIdleTimeout() {
        AuthSessionRepository sessionRepo = mock(AuthSessionRepository.class);
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        SecurityProperties secProps = new SecurityProperties();
        secProps.getJwt().setIdleTimeoutSeconds(60L);

        SessionService service = new SessionService(sessionRepo, mongoTemplate, secProps);

        assertThatThrownBy(() -> service.rotateRefreshToken("  ", "127.0.0.1"))
                .isInstanceOf(UnauthorizedException.class);

        AuthSession idleSession = new AuthSession();
        idleSession.setId("s-idle");
        idleSession.setUserId("u1");
        idleSession.setStatus(SessionStatus.ACTIVE);
        idleSession.setLastUsedAt(Instant.now().minusSeconds(600));

        when(mongoTemplate.findAndModify(
                        any(Query.class), any(Update.class), any(), eq(AuthSession.class)))
                .thenReturn(idleSession);

        assertThatThrownBy(() -> service.rotateRefreshToken("some-token", "127.0.0.1"))
                .isInstanceOf(UnauthorizedException.class);

        when(mongoTemplate.findAndModify(
                        any(Query.class), any(Update.class), any(), eq(AuthSession.class)))
                .thenReturn(null);
        AuthSession activeExisting = new AuthSession();
        activeExisting.setId("s-reused");
        activeExisting.setUserId("u1");
        activeExisting.setTokenFamilyId("fam-1");
        activeExisting.setStatus(SessionStatus.ACTIVE);
        when(sessionRepo.findByRefreshTokenHash(any())).thenReturn(Optional.of(activeExisting));

        assertThatThrownBy(() -> service.rotateRefreshToken("reused-token", "127.0.0.1"))
                .isInstanceOf(UnauthorizedException.class);
        verify(mongoTemplate)
                .updateMulti(any(Query.class), any(Update.class), eq(AuthSession.class));

        when(sessionRepo.findById("s-active"))
                .thenReturn(Optional.of(activeSessionWithExpiry(Instant.now().plusSeconds(300))));
        assertThat(service.isSessionActive("s-active")).isTrue();
        assertThat(service.isSessionActive("  ")).isFalse();
    }

    @Test
    void jwtFilterAndSecurityHandlersEnforceAuthenticationAndErrorContracts() throws Exception {
        SecurityProperties secProps = new SecurityProperties();
        secProps.getJwt()
                .setHmacSecret(
                        "test-only-64-byte-signing-secret-key-for-unit-and-mockmvc-tests-1234");
        JwtService jwtService = new JwtService(secProps);
        SessionService sessionService = mock(SessionService.class);
        UserRepository userRepo = mock(UserRepository.class);
        PermissionEvaluationService permEval = mock(PermissionEvaluationService.class);

        JwtAuthenticationFilter filter =
                new JwtAuthenticationFilter(jwtService, sessionService, userRepo, permEval);

        String token = jwtService.generateAccessToken("u1", "s1");
        User user = new User();
        user.setId("u1");
        user.setEmail("u1@example.com");
        user.setFirstName("First");
        user.setLastName("Last");
        user.setStatus(UserStatus.ACTIVE);
        user.setPasswordChangedAt(Instant.now().minusSeconds(60));

        when(sessionService.isSessionActive("s1")).thenReturn(true);
        when(userRepo.findByIdAndDeletedFalse("u1")).thenReturn(Optional.of(user));
        when(permEval.resolveAuthorities(user))
                .thenReturn(
                        new PermissionEvaluationService.ResolvedAuthorities(
                                List.of("USER"), List.of("users.read")));

        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/v1/users");
        req.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse res = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(req, res, chain);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication().getAuthorities())
                .extracting("authority")
                .containsExactly("users.read");

        user.setPasswordChangedAt(Instant.now().plusSeconds(60));
        filter.doFilter(req, res, chain);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();

        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        MockHttpServletResponse unauthRes = new MockHttpServletResponse();
        new CustomAuthenticationEntryPoint(mapper)
                .commence(req, unauthRes, new BadCredentialsException("bad"));
        assertThat(unauthRes.getStatus()).isEqualTo(401);
        assertThat(unauthRes.getContentAsString()).contains("UNAUTHORIZED");

        MockHttpServletResponse deniedRes = new MockHttpServletResponse();
        new CustomAccessDeniedHandler(mapper)
                .handle(req, deniedRes, new AccessDeniedException("denied"));
        assertThat(deniedRes.getStatus()).isEqualTo(403);
        assertThat(deniedRes.getContentAsString()).contains("FORBIDDEN");
    }

    @Test
    void adminBootstrapRunnerSeedsPermissionsRoleAndAdminUser() {
        PermissionRepository permRepo = mock(PermissionRepository.class);
        RoleRepository roleRepo = mock(RoleRepository.class);
        UserRepository userRepo = mock(UserRepository.class);
        PasswordEncoder encoder = new BCryptPasswordEncoder();
        SecurityProperties secProps = new SecurityProperties();
        secProps.getBootstrapAdmin().setEnabled(true);
        secProps.getBootstrapAdmin().setEmail("admin@example.com");
        secProps.getBootstrapAdmin().setPassword("AdminPass123!");

        when(permRepo.findByCode(any())).thenReturn(Optional.empty());
        when(permRepo.save(any(Permission.class)))
                .thenAnswer(
                        inv -> {
                            Permission p = inv.getArgument(0);
                            p.setId("p-" + p.getCode());
                            return p;
                        });

        Role adminRole = new Role();
        adminRole.setId("r-super");
        adminRole.setCode("SUPER_ADMIN");
        adminRole.setPermissionIds(Set.of());
        when(roleRepo.findByCode("SUPER_ADMIN")).thenReturn(Optional.of(adminRole));
        when(roleRepo.save(any(Role.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepo.findByNormalizedEmailAndDeletedFalse("admin@example.com"))
                .thenReturn(Optional.empty());
        when(userRepo.save(any(User.class)))
                .thenAnswer(
                        inv -> {
                            User saved = inv.getArgument(0);
                            if (saved.getId() == null) {
                                saved.setId("u1");
                            }
                            return saved;
                        });

        AdminBootstrapRunner runner =
                new AdminBootstrapRunner(permRepo, roleRepo, userRepo, encoder, secProps);
        runner.run(new DefaultApplicationArguments());

        verify(userRepo).save(any(User.class));
    }

    private AuthSession activeSessionWithExpiry(Instant expiresAt) {
        AuthSession s = new AuthSession();
        s.setId("s-active");
        s.setStatus(SessionStatus.ACTIVE);
        s.setExpiresAt(expiresAt);
        return s;
    }
}
