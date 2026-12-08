package com.starter.core.modules.session.entity;

import com.starter.core.modules.session.enums.SessionStatus;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@Document(collection = "auth_sessions")
public class AuthSession {

    @Id private String id;
    private String userId;
    private String tokenFamilyId;
    private String refreshTokenHash;
    private SessionStatus status = SessionStatus.ACTIVE;
    private String deviceName;
    private String userAgent;
    private String ipAddress;
    private Instant createdAt;
    private Instant lastUsedAt;
    private Instant expiresAt;
    private Instant revokedAt;
    private String revocationReason;

    @Version private Long version;
}
