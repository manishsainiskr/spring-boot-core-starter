package com.starter.core.infrastructure.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.starter.core.common.exception.BusinessException;
import com.starter.core.common.exception.ErrorCode;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OutboxService {

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    public <T> OutboxEvent enqueue(
            String aggregateType,
            String aggregateId,
            String eventType,
            String exchange,
            String routingKey,
            String tenantId,
            T payload) {
        String eventId = UUID.randomUUID().toString();
        String correlationId = MDC.get("correlationId");
        MessageEnvelope<T> envelope =
                new MessageEnvelope<>(
                        eventId, eventType, Instant.now(), correlationId, tenantId, payload);
        String payloadJson;
        try {
            payloadJson = objectMapper.writeValueAsString(envelope);
        } catch (JsonProcessingException ex) {
            throw new BusinessException(
                    ErrorCode.INTERNAL_SERVER_ERROR, "Failed to serialize outbox event payload.");
        }

        OutboxEvent event = new OutboxEvent();
        event.setEventId(eventId);
        event.setAggregateType(aggregateType);
        event.setAggregateId(aggregateId);
        event.setEventType(eventType);
        event.setExchange(exchange);
        event.setRoutingKey(routingKey);
        event.setPayloadJson(payloadJson);
        event.setCorrelationId(correlationId);
        event.setTenantId(tenantId);
        event.setStatus(OutboxStatus.PENDING);
        event.setNextAttemptAt(Instant.now());
        return outboxEventRepository.save(event);
    }
}
