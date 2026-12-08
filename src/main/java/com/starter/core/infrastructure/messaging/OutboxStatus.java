package com.starter.core.infrastructure.messaging;

public enum OutboxStatus {
    PENDING,
    PUBLISHED,
    FAILED
}
