package com.starter.core.modules.example.dto.response;

import java.time.Instant;

public record ExampleItemResponse(
        String id,
        String name,
        String description,
        String category,
        boolean active,
        Instant createdAt,
        Instant updatedAt) {}
