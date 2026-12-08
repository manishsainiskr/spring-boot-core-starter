package com.starter.core.infrastructure.messaging;

import java.time.Instant;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface OutboxEventRepository extends MongoRepository<OutboxEvent, String> {

    List<OutboxEvent> findTop50ByStatusAndNextAttemptAtBeforeOrderByCreatedAtAsc(
            OutboxStatus status, Instant now);
}
