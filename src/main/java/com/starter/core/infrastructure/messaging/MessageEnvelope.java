package com.starter.core.infrastructure.messaging;

import java.time.Instant;

public record MessageEnvelope<T>(
        String eventId,
        String eventType,
        Instant timestamp,
        String correlationId,
        String tenantId,
        T payload) {}
