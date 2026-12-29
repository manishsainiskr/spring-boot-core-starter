package com.starter.core.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.starter.core.common.exception.ResourceNotFoundException;
import com.starter.core.common.exception.UnauthorizedException;
import com.starter.core.config.SecurityProperties;
import com.starter.core.modules.auth.controller.AuthController;
import com.starter.core.modules.auth.controller.AuthCookieHelper;
import com.starter.core.modules.auth.controller.BffAuthController;
import com.starter.core.modules.auth.dto.response.AuthUserResponse;
import com.starter.core.modules.auth.service.AuthService;
import com.starter.core.modules.session.controller.SessionController;
import com.starter.core.modules.session.entity.AuthSession;
import com.starter.core.modules.session.enums.SessionStatus;
import com.starter.core.modules.session.repository.AuthSessionRepository;
import com.starter.core.modules.session.service.SessionService;
import com.starter.core.security.jwt.JwtService;
import com.starter.core.security.principal.AuthenticatedUser;
import jakarta.servlet.http.Cookie;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

class Phase8SecurityControllersCoverageTest {

    @Test
    void authControllerHandlesAllSpaLifecycleEndpoints() throws Exception {
        AuthService authService = mock(AuthService.class);
        SecurityProperties secProps = new SecurityProperties();
        AuthCookieHelper cookieHelper = new AuthCookieHelper(secProps);

        AuthUserResponse userDto =
                new AuthUserResponse(
                        "u1",
                        "user@example.com",
                        "Jane Doe",
                        null,
                        List.of("USER"),
                        List.of("dashboard.view"),
                        null);
        AuthenticatedUser principal =
                new AuthenticatedUser(
                        "u1",
                        "s1",
                        "user@example.com",
                        "Jane Doe",
                        List.of("USER"),
                        List.of("dashboard.view"),
                        null);

        when(authService.register(any(), any(), any(), any()))
                .thenReturn(new AuthService.AuthIssueResult(userDto, "jwt-1", "rt-1", 900L));
        when(authService.refresh(eq("rt-1"), any()))
                .thenReturn(new AuthService.RefreshIssueResult("jwt-2", "rt-2", 900L));
        when(authService.toAuthUserResponse(principal)).thenReturn(userDto);

        MockMvc mvc =
                MockMvcBuilders.standaloneSetup(new AuthController(authService, cookieHelper))
                        .setCustomArgumentResolvers(principalResolver(principal))
                        .build();

        mvc.perform(
                        post("/api/v1/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"name":"Jane Doe","email":"user@example.com","password":"StrongPass123!"}
                                        """))
                .andExpect(status().isCreated())
                .andExpect(
                        header().string("Set-Cookie", org.hamcrest.Matchers.containsString("rt-1")))
                .andExpect(jsonPath("$.data.accessToken").value("jwt-1"))
                .andExpect(jsonPath("$.data.refreshToken").doesNotExist());

        mvc.perform(
                        post("/api/v1/auth/refresh")
                                .cookie(
                                        new Cookie(
                                                secProps.getCookie().getRefreshCookieName(),
                                                "rt-1")))
                .andExpect(status().isOk())
                .andExpect(
                        header().string("Set-Cookie", org.hamcrest.Matchers.containsString("rt-2")))
                .andExpect(jsonPath("$.data.accessToken").value("jwt-2"))
                .andExpect(jsonPath("$.data.refreshToken").doesNotExist());

        mvc.perform(
                        post("/api/v1/auth/logout")
                                .cookie(
                                        new Cookie(
                                                secProps.getCookie().getRefreshCookieName(),
                                                "rt-2")))
                .andExpect(status().isOk())
                .andExpect(
                        header().string(
                                        "Set-Cookie",
                                        org.hamcrest.Matchers.containsString("Max-Age=0")));

        mvc.perform(post("/api/v1/auth/logout-all"))
                .andExpect(status().isOk())
                .andExpect(
                        header().string(
                                        "Set-Cookie",
                                        org.hamcrest.Matchers.containsString("Max-Age=0")));

        mvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("user@example.com"));

        mvc.perform(get("/api/v1/auth/session"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.authenticated").value(true))
                .andExpect(jsonPath("$.data.sessionId").value("s1"));

        mvc.perform(
                        post("/api/v1/auth/change-password")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"currentPassword":"OldPass123!","newPassword":"NewStrongPass123!"}
                                        """))
                .andExpect(status().isOk())
                .andExpect(
                        header().string(
                                        "Set-Cookie",
                                        org.hamcrest.Matchers.containsString("Max-Age=0")));
    }

    @Test
    void bffAuthAndSessionControllersHandleRequests() throws Exception {
        AuthService authService = mock(AuthService.class);
        AuthUserResponse userDto =
                new AuthUserResponse(
                        "u1",
                        "bff@example.com",
                        "BFF User",
                        null,
                        List.of("USER"),
                        List.of(),
                        null);
        when(authService.register(any(), any(), any(), any()))
                .thenReturn(new AuthService.AuthIssueResult(userDto, "jwt-b1", "rt-b1", 900L));
        when(authService.refresh(eq("rt-b1"), any()))
                .thenReturn(new AuthService.RefreshIssueResult("jwt-b2", "rt-b2", 900L));

        MockMvc bffMvc =
                MockMvcBuilders.standaloneSetup(new BffAuthController(authService)).build();

        bffMvc.perform(
                        post("/api/v1/auth/bff/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"name":"BFF User","email":"bff@example.com","password":"StrongPass123!"}
                                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.refreshToken").value("rt-b1"));

        bffMvc.perform(
                        post("/api/v1/auth/bff/refresh")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"refreshToken\":\"rt-b1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.refreshToken").value("rt-b2"));

        bffMvc.perform(
                        post("/api/v1/auth/bff/logout")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"refreshToken\":\"rt-b2\"}"))
                .andExpect(status().isOk());

        SessionService sessionService = mock(SessionService.class);
        AuthSession activeSession = new AuthSession();
        activeSession.setId("s1");
        activeSession.setDeviceName("Chrome");
        activeSession.setIpAddress("127.0.0.1");
        activeSession.setStatus(SessionStatus.ACTIVE);
        activeSession.setCreatedAt(Instant.now());
        activeSession.setLastUsedAt(Instant.now());
        activeSession.setExpiresAt(Instant.now().plusSeconds(3600));

        when(sessionService.listUserSessions("u1")).thenReturn(List.of(activeSession));
        AuthenticatedUser principal =
                new AuthenticatedUser(
                        "u1", "s1", "bff@example.com", "BFF User", List.of(), List.of(), null);

        MockMvc sessionMvc =
                MockMvcBuilders.standaloneSetup(new SessionController(sessionService))
                        .setCustomArgumentResolvers(principalResolver(principal))
                        .build();

        sessionMvc
                .perform(get("/api/v1/sessions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value("s1"))
                .andExpect(jsonPath("$.data[0].current").value(true));

        sessionMvc.perform(delete("/api/v1/sessions/s2")).andExpect(status().isOk());
        verify(sessionService).revokeSessionForUser("s2", "u1", "USER_REVOKED_SESSION");
    }

    @Test
    void jwtServiceSupportsRsaSigningAndRejectsTamperedTokens() throws Exception {
        KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
        gen.initialize(2048);
        KeyPair kp = gen.generateKeyPair();

        String privPem =
                "-----BEGIN PRIVATE KEY-----\n"
                        + Base64.getMimeEncoder(64, "\n".getBytes())
                                .encodeToString(kp.getPrivate().getEncoded())
                        + "\n-----END PRIVATE KEY-----";
        String pubPem =
                "-----BEGIN PUBLIC KEY-----\n"
                        + Base64.getMimeEncoder(64, "\n".getBytes())
                                .encodeToString(kp.getPublic().getEncoded())
                        + "\n-----END PUBLIC KEY-----";

        SecurityProperties secProps = new SecurityProperties();
        secProps.getJwt().setRsaPrivateKeyPem(privPem);
        secProps.getJwt().setRsaPublicKeyPem(pubPem);
        JwtService rsaJwtService = new JwtService(secProps);

        String token = rsaJwtService.generateAccessToken("u-rsa", "s-rsa");
        JwtService.DecodedJwt decoded = rsaJwtService.validateAndDecode(token);
        assertThat(decoded.userId()).isEqualTo("u-rsa");
        assertThat(decoded.sessionId()).isEqualTo("s-rsa");

        assertThatThrownBy(() -> rsaJwtService.validateAndDecode(token + "tamper"))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void sessionServiceEnforcesOwnershipAndMaxSessions() {
        AuthSessionRepository repo = mock(AuthSessionRepository.class);
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        SecurityProperties secProps = new SecurityProperties();
        secProps.getJwt().setMaxSessionsPerUser(1);

        AuthSession oldSession = new AuthSession();
        oldSession.setId("s-old");
        oldSession.setUserId("u1");
        oldSession.setStatus(SessionStatus.ACTIVE);
        when(repo.findByUserIdAndStatusOrderByCreatedAtAsc("u1", SessionStatus.ACTIVE))
                .thenReturn(List.of(oldSession));
        when(repo.save(any(AuthSession.class))).thenAnswer(inv -> inv.getArgument(0));

        SessionService service = new SessionService(repo, mongoTemplate, secProps);
        SessionService.CreatedSession created =
                service.createSession("u1", "Edge", "UA", "127.0.0.1");
        assertThat(created.rawRefreshToken()).isNotBlank();
        verify(mongoTemplate).updateFirst(any(), any(), eq(AuthSession.class));

        AuthSession otherUserSession = new AuthSession();
        otherUserSession.setId("s-other");
        otherUserSession.setUserId("u2");
        when(repo.findById("s-other")).thenReturn(Optional.of(otherUserSession));
        assertThatThrownBy(() -> service.revokeSessionForUser("s-other", "u1", "REVOKED"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private HandlerMethodArgumentResolver principalResolver(AuthenticatedUser principal) {
        return new HandlerMethodArgumentResolver() {
            @Override
            public boolean supportsParameter(MethodParameter parameter) {
                return parameter.hasParameterAnnotation(AuthenticationPrincipal.class)
                        && AuthenticatedUser.class.isAssignableFrom(parameter.getParameterType());
            }

            @Override
            public Object resolveArgument(
                    MethodParameter parameter,
                    ModelAndViewContainer mavContainer,
                    NativeWebRequest webRequest,
                    WebDataBinderFactory binderFactory) {
                return principal;
            }
        };
    }
}
