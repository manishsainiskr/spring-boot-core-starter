package com.starter.core.modules.verification.repository;

import com.starter.core.modules.verification.entity.VerificationToken;
import com.starter.core.modules.verification.enums.VerificationPurpose;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface VerificationTokenRepository extends MongoRepository<VerificationToken, String> {

    Optional<VerificationToken>
            findTopByTargetAndPurposeAndConsumedAtIsNullAndInvalidatedAtIsNullOrderByCreatedAtDesc(
                    String target, VerificationPurpose purpose);
}
