package com.starter.core.modules.session.repository;

import com.starter.core.modules.session.entity.AuthSession;
import com.starter.core.modules.session.enums.SessionStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface AuthSessionRepository extends MongoRepository<AuthSession, String> {
    Optional<AuthSession> findByRefreshTokenHash(String refreshTokenHash);

    List<AuthSession> findByUserIdAndStatusOrderByCreatedAtAsc(String userId, SessionStatus status);

    List<AuthSession> findByTokenFamilyId(String tokenFamilyId);

    List<AuthSession> findByUserIdOrderByCreatedAtDesc(String userId);
}
