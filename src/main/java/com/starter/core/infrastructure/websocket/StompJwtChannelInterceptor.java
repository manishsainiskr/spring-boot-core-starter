package com.starter.core.infrastructure.websocket;

import com.starter.core.common.exception.UnauthorizedException;
import com.starter.core.modules.session.service.SessionService;
import com.starter.core.modules.user.entity.User;
import com.starter.core.modules.user.enums.UserStatus;
import com.starter.core.modules.user.repository.UserRepository;
import com.starter.core.security.authorization.PermissionEvaluationService;
import com.starter.core.security.jwt.JwtService;
import com.starter.core.security.principal.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Authenticates STOMP CONNECT frames using the Authorization Bearer header (never query-string
 * tokens) so /user/queue/notifications routes exclusively to the verified user.
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.features", name = "websocket", havingValue = "true")
public class StompJwtChannelInterceptor implements ChannelInterceptor {

    private final JwtService jwtService;
    private final SessionService sessionService;
    private final UserRepository userRepository;
    private final PermissionEvaluationService permissionEvaluationService;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
            String authHeader = accessor.getFirstNativeHeader("Authorization");
            if (!StringUtils.hasText(authHeader) || !authHeader.startsWith("Bearer ")) {
                throw new UnauthorizedException("Missing Bearer token on WebSocket CONNECT.");
            }
            String token = authHeader.substring(7).trim();
            JwtService.DecodedJwt decoded = jwtService.validateAndDecode(token);
            if (!sessionService.isSessionActive(decoded.sessionId())) {
                throw new UnauthorizedException("Session is no longer active.");
            }
            User user =
                    userRepository
                            .findByIdAndDeletedFalse(decoded.userId())
                            .filter(u -> u.getStatus() == UserStatus.ACTIVE)
                            .orElseThrow(
                                    () -> new UnauthorizedException("User account is not active."));
            PermissionEvaluationService.ResolvedAuthorities resolved =
                    permissionEvaluationService.resolveAuthorities(user);
            AuthenticatedUser principal =
                    new AuthenticatedUser(
                            user.getId(),
                            decoded.sessionId(),
                            user.getEmail(),
                            user.getDisplayName(),
                            resolved.roles(),
                            resolved.permissions(),
                            user.getTenantId());
            accessor.setUser(
                    new UsernamePasswordAuthenticationToken(
                            principal, null, principal.getAuthorities()));
        }
        return message;
    }
}
