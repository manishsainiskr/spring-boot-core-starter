package com.starter.core.infrastructure.storage;

import com.starter.core.common.exception.BadRequestException;
import com.starter.core.common.exception.ResourceNotFoundException;
import com.starter.core.common.exception.StorageException;
import com.starter.core.config.AppProperties;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnMissingBean(name = "s3StorageProvider")
public class LocalStorageProvider implements StorageProvider {

    private final AppProperties appProperties;

    @Override
    public StoredObject store(String objectKey, InputStream data, long size, String contentType) {
        Path target = resolveSafePath(objectKey);
        try {
            Files.createDirectories(target.getParent());
            Files.copy(data, target, StandardCopyOption.REPLACE_EXISTING);
            return new StoredObject(objectKey, "local", size);
        } catch (IOException ex) {
            throw new StorageException("Failed to store file locally.", ex);
        }
    }

    @Override
    public InputStream load(String objectKey) {
        Path target = resolveSafePath(objectKey);
        if (!Files.exists(target)) {
            throw new ResourceNotFoundException("File", objectKey);
        }
        try {
            return Files.newInputStream(target);
        } catch (IOException ex) {
            throw new StorageException("Failed to read stored file.", ex);
        }
    }

    @Override
    public void delete(String objectKey) {
        Path target = resolveSafePath(objectKey);
        try {
            Files.deleteIfExists(target);
        } catch (IOException ex) {
            throw new StorageException("Failed to delete stored file.", ex);
        }
    }

    private Path resolveSafePath(String objectKey) {
        if (objectKey == null || objectKey.contains("..") || objectKey.contains("\0")) {
            throw new BadRequestException("Invalid storage object key.");
        }
        Path base =
                Path.of(appProperties.getStorage().getLocalBasePath()).toAbsolutePath().normalize();
        Path resolved = base.resolve(objectKey).normalize();
        if (!resolved.startsWith(base)) {
            throw new BadRequestException("Path traversal detected in storage key.");
        }
        return resolved;
    }
}
