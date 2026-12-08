package com.starter.core.modules.file.dto.response;

import java.time.Instant;

public record FileMetadataResponse(
        String id,
        String originalFilename,
        String contentType,
        long sizeBytes,
        String provider,
        String ownerId,
        boolean isPublic,
        Instant createdAt) {}
