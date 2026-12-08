package com.starter.core.modules.session.service;

import com.starter.core.common.exception.ErrorCode;
import com.starter.core.common.exception.ResourceNotFoundException;
import com.starter.core.common.exception.UnauthorizedException;
import com.starter.core.config.SecurityProperties;
import com.starter.core.modules.session.entity.AuthSession;
import com.starter.core.modules.session.enums.SessionStatus;
import com.starter.core.modules.session.repository.AuthSessionRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class SessionService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final AuthSessionRepository sessionRepository;
    private final MongoTemplate mongoTemplate;
    private final SecurityProperties securityProperties;

    public CreatedSession createSession(
            String userId, String deviceName, String userAgent, String ipAddress) {
        enforceMaxSessions(userId);

        String rawRefreshToken = generateOpaqueToken();
        String tokenHash = hashToken(rawRefreshToken);
        Instant now = Instant.now();
        Instant expiresAt =
                now.plusSeconds(securityProperties.getJwt().getRefreshExpirationSeconds());

        AuthSession session = new AuthSession();
        session.setUserId(userId);
        session.setTokenFamilyId(UUID.randomUUID().toString());
        session.setRefreshTokenHash(tokenHash);
        session.setStatus(SessionStatus.ACTIVE);
        session.setDeviceName(deviceName != null ? deviceName : "Unknown Device");
        session.setUserAgent(userAgent);
        session.setIpAddress(ipAddress);
        session.setCreatedAt(now);
        session.setLastUsedAt(now);
        session.setExpiresAt(expiresAt);

        AuthSession saved = sessionRepository.save(session);
        return new CreatedSession(saved, rawRefreshToken);
    }

    /**
     * Atomically rotates a refresh token using MongoDB findAndModify. If a token was already
     * rotated (reuse/replay detected), revokes the entire token family immediately.
     */
    public CreatedSession rotateRefreshToken(String rawRefreshToken, String ipAddress) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new UnauthorizedException("Refresh token is missing");
        }

        String oldHash = hashToken(rawRefreshToken);
        String newRawToken = generateOpaqueToken();
        String newHash = hashToken(newRawToken);
        Instant now = Instant.now();

        Query atomicQuery =
                Query.query(
                        Criteria.where("refreshTokenHash")
                                .is(oldHash)
                                .and("status")
                                .is(SessionStatus.ACTIVE)
                                .and("expiresAt")
                                .gt(now));

        Update update =
                new Update()
                        .set("refreshTokenHash", newHash)
                        .set("lastUsedAt", now)
                        .set("ipAddress", ipAddress);

        AuthSession rotated =
                mongoTemplate.findAndModify(
                        atomicQuery,
                        update,
                        FindAndModifyOptions.options().returnNew(true),
                        AuthSession.class);

        if (rotated != null) {
            Instant idleCutoff =
                    now.minusSeconds(securityProperties.getJwt().getIdleTimeoutSeconds());
            if (rotated.getLastUsedAt() != null && rotated.getLastUsedAt().isBefore(idleCutoff)) {
                revokeSession(rotated.getId(), "IDLE_TIMEOUT");
                throw new UnauthorizedException(
                        ErrorCode.SESSION_REVOKED, "Session expired due to inactivity");
            }
            return new CreatedSession(rotated, newRawToken);
        }

        // Atomic swap failed: check whether this token belonged to a session
        // (reuse/expired/revoked)
        sessionRepository
                .findByRefreshTokenHash(oldHash)
                .ifPresentOrElse(
                        existing -> {
                            if (existing.getStatus() != SessionStatus.ACTIVE) {
                                throw new UnauthorizedException(
                                        ErrorCode.SESSION_REVOKED,
                                        "Session has been revoked or expired");
                            }
                            if (existing.getExpiresAt() != null
                                    && existing.getExpiresAt().isBefore(now)) {
                                existing.setStatus(SessionStatus.EXPIRED);
                                sessionRepository.save(existing);
                                throw new UnauthorizedException("Refresh token has expired");
                            }
                            // Hash changed concurrently -> reuse/replay
                            revokeTokenFamily(
                                    existing.getTokenFamilyId(), "REFRESH_TOKEN_REUSE_DETECTED");
                            throw new UnauthorizedException(
                                    ErrorCode.REFRESH_TOKEN_REUSED,
                                    "Refresh token reuse detected; session family revoked");
                        },
                        () -> {
                            // Token hash not found -> could be a previously rotated token in a
                            // family
                            throw new UnauthorizedException(
                                    ErrorCode.REFRESH_TOKEN_REUSED,
                                    "Invalid or already rotated refresh token");
                        });

        throw new UnauthorizedException("Unable to refresh session");
    }

    public boolean isSessionActive(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            return false;
        }
        return sessionRepository
                .findById(sessionId)
                .map(
                        s ->
                                s.getStatus() == SessionStatus.ACTIVE
                                        && s.getExpiresAt() != null
                                        && s.getExpiresAt().isAfter(Instant.now()))
                .orElse(false);
    }

    public void revokeByRefreshToken(String rawRefreshToken, String reason) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        String hash = hashToken(rawRefreshToken);
        sessionRepository
                .findByRefreshTokenHash(hash)
                .ifPresent(s -> revokeSession(s.getId(), reason));
    }

    public void revokeSession(String sessionId, String reason) {
        Query query = Query.query(Criteria.where("id").is(sessionId));
        Update update =
                new Update()
                        .set("status", SessionStatus.REVOKED)
                        .set("revokedAt", Instant.now())
                        .set("revocationReason", reason);
        mongoTemplate.updateFirst(query, update, AuthSession.class);
    }

    public void revokeSessionForUser(String sessionId, String userId, String reason) {
        AuthSession session =
                sessionRepository
                        .findById(sessionId)
                        .orElseThrow(() -> new ResourceNotFoundException("Session", sessionId));
        if (!session.getUserId().equals(userId)) {
            throw new ResourceNotFoundException("Session", sessionId);
        }
        revokeSession(sessionId, reason);
    }

    public void revokeAllUserSessions(String userId, String reason) {
        Query query =
                Query.query(
                        Criteria.where("userId").is(userId).and("status").is(SessionStatus.ACTIVE));
        Update update =
                new Update()
                        .set("status", SessionStatus.REVOKED)
                        .set("revokedAt", Instant.now())
                        .set("revocationReason", reason);
        mongoTemplate.updateMulti(query, update, AuthSession.class);
    }

    public void revokeTokenFamily(String tokenFamilyId, String reason) {
        if (tokenFamilyId == null) {
            return;
        }
        log.warn("Revoking token family {} due to {}", tokenFamilyId, reason);
        Query query = Query.query(Criteria.where("tokenFamilyId").is(tokenFamilyId));
        Update update =
                new Update()
                        .set("status", SessionStatus.REVOKED)
                        .set("revokedAt", Instant.now())
                        .set("revocationReason", reason);
        mongoTemplate.updateMulti(query, update, AuthSession.class);
    }

    public List<AuthSession> listUserSessions(String userId) {
        return sessionRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    private void enforceMaxSessions(String userId) {
        int maxSessions = securityProperties.getJwt().getMaxSessionsPerUser();
        List<AuthSession> active =
                sessionRepository.findByUserIdAndStatusOrderByCreatedAtAsc(
                        userId, SessionStatus.ACTIVE);
        if (active.size() >= maxSessions) {
            int toRevoke = active.size() - maxSessions + 1;
            for (int i = 0; i < toRevoke; i++) {
                revokeSession(active.get(i).getId(), "MAX_SESSIONS_EXCEEDED");
            }
        }
    }

    public static String generateOpaqueToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hashed);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    public record CreatedSession(AuthSession session, String rawRefreshToken) {}
}
