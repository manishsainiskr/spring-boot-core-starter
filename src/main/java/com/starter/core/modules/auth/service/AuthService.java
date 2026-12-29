package com.starter.core.modules.auth.service;

import com.starter.core.common.exception.DuplicateResourceException;
import com.starter.core.common.exception.ErrorCode;
import com.starter.core.common.exception.ForbiddenException;
import com.starter.core.common.exception.UnauthorizedException;
import com.starter.core.config.FeatureFlagsProperties;
import com.starter.core.config.SecurityProperties;
import com.starter.core.modules.auth.dto.request.ChangePasswordRequest;
import com.starter.core.modules.auth.dto.request.LoginRequest;
import com.starter.core.modules.auth.dto.request.RegisterRequest;
import com.starter.core.modules.auth.dto.response.AuthResponse;
import com.starter.core.modules.auth.dto.response.AuthUserResponse;
import com.starter.core.modules.auth.dto.response.TokenRefreshResponse;
import com.starter.core.modules.session.service.SessionService;
import com.starter.core.modules.user.entity.User;
import com.starter.core.modules.user.enums.UserStatus;
import com.starter.core.modules.user.repository.UserRepository;
import com.starter.core.security.authorization.PermissionEvaluationService;
import com.starter.core.security.jwt.JwtService;
import com.starter.core.security.principal.AuthenticatedUser;
import java.time.Instant;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final PermissionEvaluationService permissionEvaluationService;
    private final SessionService sessionService;
    private final JwtService jwtService;
    private final SecurityProperties securityProperties;
    private final FeatureFlagsProperties featureFlags;
    private final MongoTemplate mongoTemplate;

    public AuthIssueResult login(
            LoginRequest request, String deviceName, String userAgent, String ipAddress) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        User user =
                userRepository
                        .findByNormalizedEmailAndDeletedFalse(normalizedEmail)
                        .orElseThrow(
                                () ->
                                        new UnauthorizedException(
                                                ErrorCode.INVALID_CREDENTIALS,
                                                "Invalid email or password."));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException(
                    ErrorCode.INVALID_CREDENTIALS, "Invalid email or password.");
        }

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ForbiddenException("Account is not active.");
        }

        mongoTemplate.updateFirst(
                Query.query(Criteria.where("_id").is(user.getId())),
                new Update().set("lastLoginAt", Instant.now()),
                User.class);

        return issueSessionAndTokens(user, deviceName, userAgent, ipAddress);
    }

    public AuthIssueResult register(
            RegisterRequest request, String deviceName, String userAgent, String ipAddress) {
        if (!featureFlags.isRegistration()) {
            throw new ForbiddenException("Public registration is disabled.");
        }

        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByNormalizedEmailAndDeletedFalse(normalizedEmail)) {
            throw new DuplicateResourceException("An account with this email already exists.");
        }

        String[] parts = request.name().trim().split("\\s+", 2);
        User user = new User();
        user.setFirstName(parts[0]);
        user.setLastName(parts.length > 1 ? parts[1] : "");
        user.setDisplayName(request.name().trim());
        user.setEmail(request.email().trim());
        user.setNormalizedEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setStatus(UserStatus.ACTIVE);
        user.setPasswordChangedAt(Instant.now());

        User saved = userRepository.save(user);
        return issueSessionAndTokens(saved, deviceName, userAgent, ipAddress);
    }

    public RefreshIssueResult refresh(String rawRefreshToken, String ipAddress) {
        SessionService.CreatedSession rotated =
                sessionService.rotateRefreshToken(rawRefreshToken, ipAddress);
        String accessToken =
                jwtService.generateAccessToken(
                        rotated.session().getUserId(), rotated.session().getId());
        long expiresIn = securityProperties.getJwt().getAccessExpirationSeconds();
        return new RefreshIssueResult(accessToken, rotated.rawRefreshToken(), expiresIn);
    }

    public void logout(String rawRefreshToken, AuthenticatedUser principal) {
        if (StringUtils.hasText(rawRefreshToken)) {
            sessionService.revokeByRefreshToken(rawRefreshToken, "USER_LOGOUT");
        } else if (principal != null && StringUtils.hasText(principal.getSessionId())) {
            sessionService.revokeSession(principal.getSessionId(), "USER_LOGOUT");
        }
    }

    public void logoutAll(AuthenticatedUser principal) {
        sessionService.revokeAllUserSessions(principal.getUserId(), "USER_LOGOUT_ALL");
    }

    public void changePassword(AuthenticatedUser principal, ChangePasswordRequest request) {
        User user =
                userRepository
                        .findByIdAndDeletedFalse(principal.getUserId())
                        .orElseThrow(() -> new UnauthorizedException("User account not found."));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new UnauthorizedException(
                    ErrorCode.INVALID_CREDENTIALS, "Current password is incorrect.");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setPasswordChangedAt(Instant.now());
        userRepository.save(user);
        sessionService.revokeAllUserSessions(user.getId(), "PASSWORD_CHANGED");
    }

    public AuthUserResponse toAuthUserResponse(User user) {
        var authorities = permissionEvaluationService.resolveAuthorities(user);
        String displayName =
                StringUtils.hasText(user.getDisplayName())
                        ? user.getDisplayName()
                        : (user.getFirstName() + " " + user.getLastName()).trim();
        return new AuthUserResponse(
                user.getId(),
                user.getEmail(),
                displayName,
                user.getAvatarFileId(),
                authorities.roles(),
                authorities.permissions(),
                user.getTenantId());
    }

    public AuthUserResponse toAuthUserResponse(AuthenticatedUser principal) {
        return new AuthUserResponse(
                principal.getUserId(),
                principal.getEmail(),
                principal.getDisplayName(),
                null,
                principal.getRoles(),
                principal.getPermissions(),
                principal.getTenantId());
    }

    private AuthIssueResult issueSessionAndTokens(
            User user, String deviceName, String userAgent, String ipAddress) {
        SessionService.CreatedSession created =
                sessionService.createSession(user.getId(), deviceName, userAgent, ipAddress);
        String accessToken =
                jwtService.generateAccessToken(user.getId(), created.session().getId());
        long expiresIn = securityProperties.getJwt().getAccessExpirationSeconds();
        AuthUserResponse userResponse = toAuthUserResponse(user);
        return new AuthIssueResult(userResponse, accessToken, created.rawRefreshToken(), expiresIn);
    }

    public record AuthIssueResult(
            AuthUserResponse user, String accessToken, String rawRefreshToken, long expiresIn) {
        public AuthResponse toSpaResponse() {
            return new AuthResponse(user, accessToken, null, expiresIn);
        }

        public AuthResponse toBffResponse() {
            return new AuthResponse(user, accessToken, rawRefreshToken, expiresIn);
        }
    }

    public record RefreshIssueResult(String accessToken, String rawRefreshToken, long expiresIn) {
        public TokenRefreshResponse toSpaResponse() {
            return new TokenRefreshResponse(accessToken, null, expiresIn);
        }

        public TokenRefreshResponse toBffResponse() {
            return new TokenRefreshResponse(accessToken, rawRefreshToken, expiresIn);
        }
    }
}
