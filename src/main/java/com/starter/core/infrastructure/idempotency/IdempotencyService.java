package com.starter.core.infrastructure.idempotency;

import com.mongodb.DuplicateKeyException;
import com.starter.core.common.exception.ConflictException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class IdempotencyService {

    private final MongoTemplate mongoTemplate;

    public ReservationResult reserveOrGet(
            String userId, String operation, String key, String requestHash, Duration ttl) {
        Instant now = Instant.now();
        IdempotencyRecord record = new IdempotencyRecord();
        record.setUserId(userId);
        record.setOperation(operation);
        record.setKey(key);
        record.setRequestHash(requestHash);
        record.setStatus(IdempotencyStatus.IN_PROGRESS);
        record.setCreatedAt(now);
        record.setExpiresAt(now.plus(ttl));

        try {
            IdempotencyRecord inserted = mongoTemplate.insert(record);
            return new ReservationResult(true, inserted);
        } catch (DuplicateKeyException | org.springframework.dao.DuplicateKeyException ex) {
            IdempotencyRecord existing =
                    mongoTemplate.findOne(
                            Query.query(
                                    Criteria.where("userId")
                                            .is(userId)
                                            .and("operation")
                                            .is(operation)
                                            .and("key")
                                            .is(key)),
                            IdempotencyRecord.class);
            if (existing == null) {
                throw new ConflictException("Idempotency reservation conflict.");
            }
            if (!existing.getRequestHash().equals(requestHash)) {
                throw new ConflictException(
                        "Idempotency-Key was already used with a different request payload.");
            }
            if (existing.getStatus() == IdempotencyStatus.IN_PROGRESS) {
                throw new ConflictException(
                        "A request with this Idempotency-Key is currently in progress.");
            }
            return new ReservationResult(false, existing);
        }
    }

    public void complete(String recordId, int httpStatus, String responseBodyJson) {
        mongoTemplate.updateFirst(
                Query.query(Criteria.where("_id").is(recordId)),
                new Update()
                        .set("status", IdempotencyStatus.COMPLETED)
                        .set("httpStatus", httpStatus)
                        .set("responseBodyJson", responseBodyJson),
                IdempotencyRecord.class);
    }

    public void release(String recordId) {
        mongoTemplate.remove(
                Query.query(Criteria.where("_id").is(recordId)), IdempotencyRecord.class);
    }

    public String hashPayload(String rawPayload) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash =
                    digest.digest(
                            (rawPayload != null ? rawPayload : "")
                                    .getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    public record ReservationResult(boolean acquired, IdempotencyRecord record) {}
}
