package com.starter.core.modules.example.dto.request;

import jakarta.validation.constraints.Size;

public record UpdateExampleItemRequest(
        @Size(min = 2, max = 120) String name,
        @Size(max = 500) String description,
        @Size(max = 60) String category,
        Boolean active) {}
