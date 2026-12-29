package com.starter.core.infrastructure.ratelimit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.starter.core.common.constants.ApiConstants;
import com.starter.core.common.exception.ErrorCode;
import com.starter.core.common.response.FilterErrorResponseWriter;
import com.starter.core.config.SecurityProperties;
import com.starter.core.security.principal.AuthenticatedUser;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "app.features",
        name = "rate-limiting",
        havingValue = "true",
        matchIfMissing = true)
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimitStore rateLimitStore;
    private final SecurityProperties securityProperties;
    private final ObjectMapper objectMapper;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path == null || !path.startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        SecurityProperties.RateLimit cfg = securityProperties.getRateLimit();
        if (!cfg.isEnabled()) {
            filterChain.doFilter(request, response);
            return;
        }

        String path = request.getRequestURI();
        String bucket;
        int maxRequests;
        Duration window;

        if (path.startsWith(ApiConstants.ROUTE_AUTH + "/login")
                || path.startsWith(ApiConstants.ROUTE_AUTH_BFF + "/login")) {
            bucket = "auth-login";
            maxRequests = cfg.getLoginMaxAttempts();
            window = Duration.ofSeconds(cfg.getLoginWindowSeconds());
        } else if (path.startsWith(ApiConstants.ROUTE_VERIFICATION_OTP)) {
            bucket = "otp";
            maxRequests = cfg.getOtpMaxAttempts();
            window = Duration.ofSeconds(cfg.getOtpWindowSeconds());
        } else {
            bucket = "api";
            maxRequests = cfg.getApiMaxRequests();
            window = Duration.ofSeconds(cfg.getApiWindowSeconds());
        }

        String identity = resolveClientIdentity(request);
        String key = "rl:" + bucket + ":" + identity;

        try {
            RateLimitStore.RateLimitDecision decision =
                    rateLimitStore.tryConsume(key, maxRequests, window);
            response.setHeader(
                    ApiConstants.HEADER_RATE_LIMIT_REMAINING, String.valueOf(decision.remaining()));
            if (!decision.allowed()) {
                writeTooManyRequests(response, request, decision.retryAfterSeconds());
                return;
            }
        } catch (Exception ex) {
            if (cfg.isFailClosedOnStoreUnavailable()) {
                writeTooManyRequests(response, request, 60L);
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private String resolveClientIdentity(HttpServletRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedUser user) {
            return "user:" + user.getUserId();
        }
        String remoteAddr = request.getRemoteAddr();
        if (securityProperties.getTrustedProxies().contains(remoteAddr)) {
            String forwarded = request.getHeader(ApiConstants.HEADER_FORWARDED_FOR);
            if (StringUtils.hasText(forwarded)) {
                return "ip:" + forwarded.split(",", 2)[0].trim();
            }
        }
        return "ip:" + remoteAddr;
    }

    private void writeTooManyRequests(
            HttpServletResponse response, HttpServletRequest request, long retryAfterSeconds)
            throws IOException {
        response.setHeader(ApiConstants.HEADER_RETRY_AFTER, String.valueOf(retryAfterSeconds));
        FilterErrorResponseWriter.write(
                response,
                objectMapper,
                HttpStatus.TOO_MANY_REQUESTS,
                ErrorCode.RATE_LIMIT_EXCEEDED,
                "Too many requests. Please retry after " + retryAfterSeconds + " seconds.");
    }
}
