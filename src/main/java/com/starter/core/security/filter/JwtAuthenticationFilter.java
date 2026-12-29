package com.starter.core.security.filter;

import com.starter.core.common.constants.ApiConstants;
import com.starter.core.modules.session.service.SessionService;
import com.starter.core.modules.user.entity.User;
import com.starter.core.modules.user.enums.UserStatus;
import com.starter.core.modules.user.repository.UserRepository;
import com.starter.core.security.authorization.PermissionEvaluationService;
import com.starter.core.security.jwt.JwtService;
import com.starter.core.security.principal.AuthenticatedUser;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final SessionService sessionService;
    private final UserRepository userRepository;
    private final PermissionEvaluationService permissionEvaluationService;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (!StringUtils.hasText(header) || !header.startsWith(ApiConstants.BEARER_PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = header.substring(ApiConstants.BEARER_PREFIX.length()).trim();
        try {
            JwtService.DecodedJwt decoded = jwtService.validateAndDecode(token);
            if (!sessionService.isSessionActive(decoded.sessionId())) {
                SecurityContextHolder.clearContext();
                filterChain.doFilter(request, response);
                return;
            }

            User user = userRepository.findByIdAndDeletedFalse(decoded.userId()).orElse(null);
            if (user == null || user.getStatus() != UserStatus.ACTIVE) {
                SecurityContextHolder.clearContext();
                filterChain.doFilter(request, response);
                return;
            }

            if (user.getPasswordChangedAt() != null
                    && decoded.issuedAt().isBefore(user.getPasswordChangedAt())) {
                SecurityContextHolder.clearContext();
                filterChain.doFilter(request, response);
                return;
            }

            var authorities = permissionEvaluationService.resolveAuthorities(user);
            String displayName =
                    StringUtils.hasText(user.getDisplayName())
                            ? user.getDisplayName()
                            : (user.getFirstName() + " " + user.getLastName()).trim();

            AuthenticatedUser principal =
                    new AuthenticatedUser(
                            user.getId(),
                            decoded.sessionId(),
                            user.getEmail(),
                            displayName,
                            authorities.roles(),
                            authorities.permissions(),
                            user.getTenantId());

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            principal, null, principal.getAuthorities());
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        } catch (Exception ex) {
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }
}
