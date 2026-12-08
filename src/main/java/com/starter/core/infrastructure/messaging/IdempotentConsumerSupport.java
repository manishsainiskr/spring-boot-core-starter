package com.starter.core.infrastructure.messaging;

import com.mongodb.DuplicateKeyException;
import java.time.Instant;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/** Ensures at-least-once RabbitMQ message handlers process each eventId at most once. */
@Component
@RequiredArgsConstructor
public class IdempotentConsumerSupport {

    private final MongoTemplate mongoTemplate;

    public boolean tryClaimEvent(String eventId, String consumerGroup) {
        if (!StringUtils.hasText(eventId)) {
            return false;
        }
        String compositeId = consumerGroup + ":" + eventId;
        try {
            ProcessedMessage record = new ProcessedMessage();
            record.setId(compositeId);
            record.setEventId(eventId);
            record.setConsumerGroup(consumerGroup);
            record.setProcessedAt(Instant.now());
            mongoTemplate.insert(record);
            return true;
        } catch (DuplicateKeyException | org.springframework.dao.DuplicateKeyException ex) {
            return false;
        }
    }

    @Getter
    @Setter
    @Document(collection = "processed_messages")
    public static class ProcessedMessage {
        @Id private String id;
        private String eventId;
        private String consumerGroup;
        private Instant processedAt;
    }
}
