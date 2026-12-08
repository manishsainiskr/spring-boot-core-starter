package com.starter.core.infrastructure.idempotency;

import java.time.Instant;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@Document(collection = "idempotency_records")
public class IdempotencyRecord {

    @Id private String id;
    private String userId;
    private String operation;
    private String key;
    private String requestHash;
    private IdempotencyStatus status = IdempotencyStatus.IN_PROGRESS;
    private int httpStatus;
    private String responseBodyJson;
    private Instant createdAt = Instant.now();
    private Instant expiresAt;
}
