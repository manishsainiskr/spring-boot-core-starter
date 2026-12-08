package com.starter.core.security.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.starter.core.common.exception.ErrorCode;
import com.starter.core.common.response.ApiErrorResponse;
import com.starter.core.config.SecurityProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Protects server-to-server BFF endpoints (/api/v1/auth/bff/**) using constant-time service
 * credential verification. Arbitrary browser headers cannot grant BFF access.
 */
@Component
@RequiredArgsConstructor
public class BffServiceAuthenticationFilter extends OncePerRequestFilter {

    public static final String BFF_SERVICE_ID_HEADER = "X-BFF-Service-Id";
    public static final String BFF_SERVICE_SECRET_HEADER = "X-BFF-Service-Secret";
    public static final String BFF_AUTHENTICATED_ATTR = "BFF_SERVICE_AUTHENTICATED";

    private final SecurityProperties securityProperties;
    private final ObjectMapper objectMapper;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path == null || !path.startsWith("/api/v1/auth/bff/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        SecurityProperties.Bff bff = securityProperties.getBff();
        if (!bff.isEnabled() || !StringUtils.hasText(bff.getServiceSecret())) {
            reject(
                    response,
                    HttpStatus.FORBIDDEN,
                    ErrorCode.FORBIDDEN,
                    "BFF endpoint is disabled.");
            return;
        }

        String serviceId = request.getHeader(BFF_SERVICE_ID_HEADER);
        String serviceSecret = request.getHeader(BFF_SERVICE_SECRET_HEADER);

        boolean validId =
                StringUtils.hasText(serviceId)
                        && MessageDigest.isEqual(
                                bff.getServiceId().getBytes(StandardCharsets.UTF_8),
                                serviceId.getBytes(StandardCharsets.UTF_8));
        boolean validSecret =
                StringUtils.hasText(serviceSecret)
                        && MessageDigest.isEqual(
                                bff.getServiceSecret().getBytes(StandardCharsets.UTF_8),
                                serviceSecret.getBytes(StandardCharsets.UTF_8));

        if (!validId || !validSecret) {
            reject(
                    response,
                    HttpStatus.UNAUTHORIZED,
                    ErrorCode.UNAUTHORIZED,
                    "Invalid BFF service credentials.");
            return;
        }

        request.setAttribute(BFF_AUTHENTICATED_ATTR, Boolean.TRUE);
        filterChain.doFilter(request, response);
    }

    private void reject(
            HttpServletResponse response, HttpStatus status, ErrorCode code, String message)
            throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(
                response.getOutputStream(),
                ApiErrorResponse.of(status.value(), code.name(), message, null));
    }
}
