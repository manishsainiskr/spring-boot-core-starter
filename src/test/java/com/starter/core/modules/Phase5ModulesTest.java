package com.starter.core.modules;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.starter.core.common.exception.BadRequestException;
import com.starter.core.common.exception.ConflictException;
import com.starter.core.config.SecurityProperties;
import com.starter.core.infrastructure.email.EmailProvider;
import com.starter.core.infrastructure.idempotency.IdempotencyRecord;
import com.starter.core.infrastructure.idempotency.IdempotencyService;
import com.starter.core.infrastructure.idempotency.IdempotencyStatus;
import com.starter.core.infrastructure.ratelimit.InMemoryRateLimitStore;
import com.starter.core.infrastructure.ratelimit.RateLimitFilter;
import com.starter.core.modules.audit.service.SensitiveDataMasker;
import com.starter.core.modules.notification.repository.NotificationRepository;
import com.starter.core.modules.notification.service.NotificationService;
import com.starter.core.modules.tenant.Tenant;
import com.starter.core.modules.tenant.TenantContext;
import com.starter.core.modules.tenant.TenantRepository;
import com.starter.core.modules.tenant.TenantResolutionFilter;
import com.starter.core.security.principal.AuthenticatedUser;
import jakarta.servlet.FilterChain;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class Phase5ModulesTest {

    @AfterEach
    void cleanupContext() {
        SecurityContextHolder.clearContext();
        TenantContext.clear();
    }

    @Test
    void sensitiveDataMaskerMasksNestedSecretsRecursively() {
        SensitiveDataMasker masker = new SensitiveDataMasker();
        Map<String, Object> payload =
                Map.of(
                        "email",
                        "user@example.com",
                        "password",
                        "SuperSecret123!",
                        "nested",
                        Map.of(
                                "refreshToken", "rt-12345",
                                "safeField", "visible"),
                        "items",
                        List.of(Map.of("apiKey", "key-999", "label", "ok")));

        Map<String, Object> masked = masker.maskMap(payload);
        assertThat(masked.get("email")).isEqualTo("user@example.com");
        assertThat(masked.get("password")).isEqualTo("***REDACTED***");

        @SuppressWarnings("unchecked")
        Map<String, Object> nested = (Map<String, Object>) masked.get("nested");
        assertThat(nested.get("refreshToken")).isEqualTo("***REDACTED***");
        assertThat(nested.get("safeField")).isEqualTo("visible");

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) masked.get("items");
        assertThat(items.getFirst().get("apiKey")).isEqualTo("***REDACTED***");
        assertThat(items.getFirst().get("label")).isEqualTo("ok");
    }

    @Test
    void idempotencyServiceDetectsPayloadMismatchAndReplaysCompleted() {
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        IdempotencyService service = new IdempotencyService(mongoTemplate);

        String hash1 = service.hashPayload("{\"amount\":100}");
        String hash2 = service.hashPayload("{\"amount\":200}");

        IdempotencyRecord existing = new IdempotencyRecord();
        existing.setId("idem-1");
        existing.setUserId("u1");
        existing.setOperation("POST:/api/v1/orders");
        existing.setKey("key-1");
        existing.setRequestHash(hash1);
        existing.setStatus(IdempotencyStatus.COMPLETED);
        existing.setHttpStatus(201);
        existing.setResponseBodyJson("{\"id\":\"ord-1\"}");

        when(mongoTemplate.insert(any(IdempotencyRecord.class)))
                .thenThrow(new DuplicateKeyException("duplicate"));
        when(mongoTemplate.findOne(any(Query.class), eq(IdempotencyRecord.class)))
                .thenReturn(existing);

        IdempotencyService.ReservationResult replay =
                service.reserveOrGet(
                        "u1", "POST:/api/v1/orders", "key-1", hash1, Duration.ofHours(24));
        assertThat(replay.acquired()).isFalse();
        assertThat(replay.record().getHttpStatus()).isEqualTo(201);

        assertThatThrownBy(
                        () ->
                                service.reserveOrGet(
                                        "u1",
                                        "POST:/api/v1/orders",
                                        "key-1",
                                        hash2,
                                        Duration.ofHours(24)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void rateLimitFilterReturns429WhenLimitExceeded() throws Exception {
        SecurityProperties props = new SecurityProperties();
        props.getRateLimit().setEnabled(true);
        props.getRateLimit().setLoginMaxAttempts(2);
        props.getRateLimit().setLoginWindowSeconds(60);

        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        RateLimitFilter filter = new RateLimitFilter(new InMemoryRateLimitStore(), props, mapper);
        FilterChain chain = mock(FilterChain.class);

        for (int i = 0; i < 2; i++) {
            MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/v1/auth/login");
            req.setRemoteAddr("10.0.0.5");
            MockHttpServletResponse res = new MockHttpServletResponse();
            filter.doFilter(req, res, chain);
            assertThat(res.getStatus()).isEqualTo(200);
        }

        MockHttpServletRequest blockedReq =
                new MockHttpServletRequest("POST", "/api/v1/auth/login");
        blockedReq.setRemoteAddr("10.0.0.5");
        MockHttpServletResponse blockedRes = new MockHttpServletResponse();
        filter.doFilter(blockedReq, blockedRes, chain);

        assertThat(blockedRes.getStatus()).isEqualTo(429);
        assertThat(blockedRes.getHeader("Retry-After")).isNotBlank();
        assertThat(blockedRes.getContentAsString()).contains("RATE_LIMIT_EXCEEDED");
    }

    @Test
    void tenantResolutionFilterBlocksCrossTenantSpoofingAndClearsContext() throws Exception {
        TenantRepository tenantRepo = mock(TenantRepository.class);
        Tenant t1 = new Tenant();
        t1.setId("tenant-a");
        t1.setCode("tenant-a");
        t1.setActive(true);
        when(tenantRepo.findByIdAndActiveTrue("tenant-a")).thenReturn(Optional.of(t1));

        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        TenantResolutionFilter filter = new TenantResolutionFilter(tenantRepo, mapper);
        FilterChain chain = mock(FilterChain.class);

        AuthenticatedUser user =
                new AuthenticatedUser(
                        "u1",
                        "s1",
                        "u1@example.com",
                        "User 1",
                        List.of("USER"),
                        List.of(),
                        "tenant-a");
        SecurityContextHolder.getContext()
                .setAuthentication(
                        new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));

        MockHttpServletRequest spoofedReq = new MockHttpServletRequest("GET", "/api/v1/users");
        spoofedReq.addHeader("X-Tenant-ID", "tenant-b");
        MockHttpServletResponse spoofedRes = new MockHttpServletResponse();
        filter.doFilter(spoofedReq, spoofedRes, chain);
        assertThat(spoofedRes.getStatus()).isEqualTo(403);
        assertThat(TenantContext.getCurrentTenantId()).isNull();

        MockHttpServletRequest validReq = new MockHttpServletRequest("GET", "/api/v1/users");
        MockHttpServletResponse validRes = new MockHttpServletResponse();
        filter.doFilter(validReq, validRes, chain);
        assertThat(validRes.getStatus()).isEqualTo(200);
        assertThat(TenantContext.getCurrentTenantId()).isNull();
    }

    @Test
    void notificationServiceValidatesActionUrls() {
        NotificationService service =
                new NotificationService(
                        mock(NotificationRepository.class),
                        mock(MongoTemplate.class),
                        mock(EmailProvider.class),
                        Optional.empty(),
                        Optional.empty());

        assertThat(service.validateActionUrl("/dashboard/orders/1"))
                .isEqualTo("/dashboard/orders/1");
        assertThat(service.validateActionUrl("https://example.com/orders"))
                .isEqualTo("https://example.com/orders");
        assertThatThrownBy(() -> service.validateActionUrl("javascript:alert(1)"))
                .isInstanceOf(BadRequestException.class);
    }
}
