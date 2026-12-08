package com.starter.core.infrastructure.messaging;

import com.starter.core.infrastructure.mongodb.BaseDocument;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@Document(collection = "outbox_events")
public class OutboxEvent extends BaseDocument {

    private String eventId;
    private String aggregateType;
    private String aggregateId;
    private String eventType;
    private String exchange;
    private String routingKey;
    private String payloadJson;
    private String correlationId;
    private String tenantId;
    private OutboxStatus status = OutboxStatus.PENDING;
    private int retryCount = 0;
    private int maxRetries = 5;
    private Instant nextAttemptAt = Instant.now();
    private Instant publishedAt;
    private String lastError;
}
