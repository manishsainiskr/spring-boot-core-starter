package com.starter.core.infrastructure.storage;

import java.io.InputStream;
import java.time.Duration;
import java.util.Optional;

public interface StorageProvider {

    StoredObject store(String objectKey, InputStream data, long size, String contentType);

    InputStream load(String objectKey);

    void delete(String objectKey);

    default Optional<String> generatePresignedUrl(String objectKey, Duration ttl) {
        return Optional.empty();
    }

    record StoredObject(String objectKey, String provider, long sizeBytes) {}
}
