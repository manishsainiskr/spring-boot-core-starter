package com.starter.core.modules.verification.service;

import com.starter.core.modules.verification.entity.VerificationToken;
import com.starter.core.modules.verification.enums.VerificationPurpose;
import com.starter.core.modules.verification.repository.VerificationTokenRepository;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnMissingBean(name = "redisVerificationStore")
public class MongoVerificationStore implements VerificationStore {

    private final VerificationTokenRepository repository;
    private final MongoTemplate mongoTemplate;

    @Override
    public Optional<VerificationToken> findLatestActive(
            String target, VerificationPurpose purpose) {
        return repository
                .findTopByTargetAndPurposeAndConsumedAtIsNullAndInvalidatedAtIsNullOrderByCreatedAtDesc(
                        target, purpose);
    }

    @Override
    public void invalidateActive(String target, VerificationPurpose purpose, Instant now) {
        Query query =
                Query.query(
                        Criteria.where("target")
                                .is(target)
                                .and("purpose")
                                .is(purpose)
                                .and("consumedAt")
                                .is(null)
                                .and("invalidatedAt")
                                .is(null));
        mongoTemplate.updateMulti(
                query, new Update().set("invalidatedAt", now), VerificationToken.class);
    }

    @Override
    public VerificationToken save(VerificationToken token) {
        return repository.save(token);
    }

    @Override
    public void incrementAttempts(String tokenId) {
        mongoTemplate.updateFirst(
                Query.query(Criteria.where("_id").is(tokenId)),
                new Update().inc("attempts", 1),
                VerificationToken.class);
    }

    @Override
    public boolean consumeAtomically(String tokenId, Instant consumedAt) {
        Query query =
                Query.query(
                        Criteria.where("_id")
                                .is(tokenId)
                                .and("consumedAt")
                                .is(null)
                                .and("invalidatedAt")
                                .is(null));
        VerificationToken updated =
                mongoTemplate.findAndModify(
                        query,
                        new Update().set("consumedAt", consumedAt),
                        FindAndModifyOptions.options().returnNew(true),
                        VerificationToken.class);
        return updated != null;
    }
}
