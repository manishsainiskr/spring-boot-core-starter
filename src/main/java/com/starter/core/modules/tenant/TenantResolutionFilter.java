package com.starter.core.modules.tenant;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.starter.core.common.exception.ErrorCode;
import com.starter.core.common.response.ApiErrorResponse;
import com.starter.core.security.principal.AuthenticatedUser;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Resolves and validates tenant context when multi-tenancy is enabled. Authenticated user tenantId
 * is authoritative and cross-tenant X-Tenant-ID headers are rejected.
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.features", name = "multi-tenancy", havingValue = "true")
public class TenantResolutionFilter extends OncePerRequestFilter {

    public static final String TENANT_HEADER = "X-Tenant-ID";

    private final TenantRepository tenantRepository;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        try {
            String headerTenant = request.getHeader(TENANT_HEADER);
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String principalTenant = null;
            if (auth != null && auth.getPrincipal() instanceof AuthenticatedUser user) {
                principalTenant = user.getTenantId();
            }

            if (StringUtils.hasText(principalTenant)
                    && StringUtils.hasText(headerTenant)
                    && !principalTenant.equals(headerTenant.trim())) {
                writeForbidden(response, request, "Cross-tenant access is forbidden.");
                return;
            }

            String resolvedTenant =
                    StringUtils.hasText(principalTenant)
                            ? principalTenant
                            : (StringUtils.hasText(headerTenant) ? headerTenant.trim() : null);

            if (StringUtils.hasText(resolvedTenant)) {
                boolean active =
                        tenantRepository.findByIdAndActiveTrue(resolvedTenant).isPresent()
                                || tenantRepository
                                        .findByCodeAndActiveTrue(resolvedTenant)
                                        .isPresent();
                if (!active) {
                    writeForbidden(response, request, "Unknown or inactive tenant.");
                    return;
                }
                TenantContext.setCurrentTenantId(resolvedTenant);
                MDC.put("tenantId", resolvedTenant);
            }

            filterChain.doFilter(request, response);
        } finally {
            TenantContext.clear();
            MDC.remove("tenantId");
        }
    }

    private void writeForbidden(
            HttpServletResponse response, HttpServletRequest request, String message)
            throws IOException {
        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        ApiErrorResponse error =
                ApiErrorResponse.of(
                        HttpStatus.FORBIDDEN.value(), ErrorCode.FORBIDDEN.name(), message, null);
        objectMapper.writeValue(response.getWriter(), error);
    }
}
