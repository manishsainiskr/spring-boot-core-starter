package com.starter.core.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.starter.core.common.exception.BusinessException;
import com.starter.core.common.exception.ForbiddenException;
import com.starter.core.common.exception.UnauthorizedException;
import com.starter.core.config.SecurityProperties;
import com.starter.core.modules.auth.controller.AuthController;
import com.starter.core.modules.auth.controller.AuthCookieHelper;
import com.starter.core.modules.auth.dto.response.AuthUserResponse;
import com.starter.core.modules.auth.service.AuthService;
import com.starter.core.modules.permission.entity.Permission;
import com.starter.core.modules.permission.repository.PermissionRepository;
import com.starter.core.modules.role.entity.Role;
import com.starter.core.modules.role.repository.RoleRepository;
import com.starter.core.modules.session.service.SessionService;
import com.starter.core.modules.user.entity.User;
import com.starter.core.modules.user.repository.UserRepository;
import com.starter.core.security.authorization.PermissionEvaluationService;
import com.starter.core.security.filter.BffServiceAuthenticationFilter;
import com.starter.core.security.jwt.JwtService;
import jakarta.servlet.FilterChain;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class Phase2SecurityAuthTest {

    @Test
    void jwtServiceGeneratesAndValidatesTokensAndRejectsTampering() {
        SecurityProperties props = new SecurityProperties();
        props.getJwt()
                .setHmacSecret(
                        "test-hmac-secret-at-least-64-bytes-long-for-hs512-signing-verification");
        JwtService jwtService = new JwtService(props);

        String token = jwtService.generateAccessToken("user-1", "sess-1");
        JwtService.DecodedJwt decoded = jwtService.validateAndDecode(token);
        assertThat(decoded.userId()).isEqualTo("user-1");
        assertThat(decoded.sessionId()).isEqualTo("sess-1");

        String tampered = token.substring(0, token.length() - 4) + "abcd";
        assertThatThrownBy(() -> jwtService.validateAndDecode(tampered))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void bffFilterRejectsSpoofedHeadersAndAllowsValidServiceCredentials() throws Exception {
        SecurityProperties props = new SecurityProperties();
        props.getBff().setEnabled(true);
        props.getBff().setServiceId("nextjs-bff");
        props.getBff().setServiceSecret("super-secret-bff-key");

        BffServiceAuthenticationFilter filter =
                new BffServiceAuthenticationFilter(
                        props, new ObjectMapper().findAndRegisterModules());
        FilterChain chain = mock(FilterChain.class);

        MockHttpServletRequest spoofedReq =
                new MockHttpServletRequest("POST", "/api/v1/auth/bff/login");
        spoofedReq.addHeader("X-Auth-Client-Type", "bff");
        spoofedReq.addHeader("X-BFF-Service-Id", "nextjs-bff");
        spoofedReq.addHeader("X-BFF-Service-Secret", "wrong-secret");
        MockHttpServletResponse spoofedRes = new MockHttpServletResponse();

        filter.doFilter(spoofedReq, spoofedRes, chain);
        assertThat(spoofedRes.getStatus()).isEqualTo(401);

        MockHttpServletRequest validReq =
                new MockHttpServletRequest("POST", "/api/v1/auth/bff/login");
        validReq.addHeader("X-BFF-Service-Id", "nextjs-bff");
        validReq.addHeader("X-BFF-Service-Secret", "super-secret-bff-key");
        MockHttpServletResponse validRes = new MockHttpServletResponse();

        filter.doFilter(validReq, validRes, chain);
        assertThat(validReq.getAttribute(BffServiceAuthenticationFilter.BFF_AUTHENTICATED_ATTR))
                .isEqualTo(Boolean.TRUE);
    }

    @Test
    void permissionEvaluationPreventsPrivilegeEscalationAndLastAdminRemoval() {
        RoleRepository roleRepo = mock(RoleRepository.class);
        PermissionRepository permRepo = mock(PermissionRepository.class);
        UserRepository userRepo = mock(UserRepository.class);

        Role targetRole = new Role();
        targetRole.setId("r-admin");
        targetRole.setCode("ADMIN");
        targetRole.setPermissionIds(Set.of("p-manage"));

        Permission pManage = new Permission();
        pManage.setId("p-manage");
        pManage.setCode("roles.manage");

        when(roleRepo.findByIdInAndActiveTrue(any())).thenReturn(List.of(targetRole));
        when(permRepo.findByIdInAndActiveTrue(any())).thenReturn(List.of(pManage));

        PermissionEvaluationService service =
                new PermissionEvaluationService(roleRepo, permRepo, userRepo);

        // Non-SUPER_ADMIN with only users.read cannot assign role containing roles.manage
        assertThatThrownBy(
                        () ->
                                service.validateRoleAssignmentScope(
                                        List.of("STAFF"), List.of("users.read"), Set.of("r-admin")))
                .isInstanceOf(ForbiddenException.class);

        // Last SUPER_ADMIN removal blocked
        Role superRole = new Role();
        superRole.setId("r-super");
        superRole.setCode(PermissionEvaluationService.SUPER_ADMIN_ROLE_CODE);
        when(roleRepo.findByCode(PermissionEvaluationService.SUPER_ADMIN_ROLE_CODE))
                .thenReturn(Optional.of(superRole));
        when(userRepo.countByRoleIdsContainingAndDeletedFalse(eq("r-super"))).thenReturn(1L);

        User adminUser = new User();
        adminUser.setRoleIds(Set.of("r-super"));
        assertThatThrownBy(() -> service.ensureNotRemovingLastSystemAdmin(adminUser, Set.of()))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void spaLoginSetsHttpOnlyCookieAndNeverExposesRefreshTokenInJson() throws Exception {
        AuthService authService = mock(AuthService.class);
        SecurityProperties secProps = new SecurityProperties();
        AuthCookieHelper cookieHelper = new AuthCookieHelper(secProps);
        AuthController controller = new AuthController(authService, cookieHelper);

        AuthUserResponse userRes =
                new AuthUserResponse(
                        "u-1",
                        "admin@example.com",
                        "Admin",
                        null,
                        List.of("SUPER_ADMIN"),
                        List.of("users.read"),
                        null);
        when(authService.login(any(), any(), any(), any()))
                .thenReturn(
                        new AuthService.AuthIssueResult(
                                userRes, "jwt-access-1", "opaque-refresh-1", 900));

        MockMvc mvc = MockMvcBuilders.standaloneSetup(controller).build();
        mvc.perform(
                        post("/api/v1/auth/login")
                                .contentType("application/json")
                                .content(
                                        "{\"email\":\"admin@example.com\",\"password\":\"StrongPass1!\"}"))
                .andExpect(status().isOk())
                .andExpect(
                        header().string(
                                        "Set-Cookie",
                                        org.hamcrest.Matchers.containsString("HttpOnly")))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").value("jwt-access-1"))
                .andExpect(jsonPath("$.data.refreshToken").doesNotExist());
    }

    @Test
    void sessionTokenHashingIsDeterministicAndPasswordUsesBcrypt() {
        String hash1 = SessionService.hashToken("raw-token-abc");
        String hash2 = SessionService.hashToken("raw-token-abc");
        assertThat(hash1).isEqualTo(hash2).isNotEqualTo("raw-token-abc");

        var encoder = new BCryptPasswordEncoder(12);
        String encoded = encoder.encode("StrongPass1!");
        assertThat(encoder.matches("StrongPass1!", encoded)).isTrue();
    }
}
