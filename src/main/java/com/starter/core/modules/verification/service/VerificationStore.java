package com.starter.core.modules.verification.service;

import com.starter.core.modules.verification.entity.VerificationToken;
import com.starter.core.modules.verification.enums.VerificationPurpose;
import java.time.Instant;
import java.util.Optional;

public interface VerificationStore {

    Optional<VerificationToken> findLatestActive(String target, VerificationPurpose purpose);

    void invalidateActive(String target, VerificationPurpose purpose, Instant now);

    VerificationToken save(VerificationToken token);

    void incrementAttempts(String tokenId);

    boolean consumeAtomically(String tokenId, Instant consumedAt);
}
