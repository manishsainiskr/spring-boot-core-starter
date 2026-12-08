package com.starter.core.modules.file.service;

import com.starter.core.common.exception.ForbiddenException;
import com.starter.core.common.exception.ResourceNotFoundException;
import com.starter.core.common.exception.StorageException;
import com.starter.core.infrastructure.storage.FileSecurityValidator;
import com.starter.core.infrastructure.storage.StorageProvider;
import com.starter.core.modules.file.dto.response.FileMetadataResponse;
import com.starter.core.modules.file.entity.FileMetadata;
import com.starter.core.modules.file.repository.FileMetadataRepository;
import com.starter.core.security.authorization.PermissionEvaluationService;
import com.starter.core.security.principal.AuthenticatedUser;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class FileStorageService {

    private final StorageProvider storageProvider;
    private final FileSecurityValidator securityValidator;
    private final FileMetadataRepository fileMetadataRepository;

    public FileMetadataResponse upload(MultipartFile file, AuthenticatedUser actor) {
        String safeName = securityValidator.sanitizeFilename(file.getOriginalFilename());
        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException ex) {
            throw new StorageException("Failed to read uploaded file.", ex);
        }

        byte[] header = new byte[Math.min(16, content.length)];
        System.arraycopy(content, 0, header, 0, header.length);
        securityValidator.validateFile(file.getContentType(), content.length, header);

        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        String objectKey =
                String.format(
                        "%d/%02d/%s_%s",
                        today.getYear(), today.getMonthValue(), UUID.randomUUID(), safeName);

        StorageProvider.StoredObject stored =
                storageProvider.store(
                        objectKey,
                        new ByteArrayInputStream(content),
                        content.length,
                        file.getContentType());

        FileMetadata metadata = new FileMetadata();
        metadata.setOriginalFilename(safeName);
        metadata.setObjectKey(stored.objectKey());
        metadata.setContentType(file.getContentType());
        metadata.setSizeBytes(stored.sizeBytes());
        metadata.setProvider(stored.provider());
        metadata.setOwnerId(actor.getUserId());
        metadata.setPublic(false);

        return toResponse(fileMetadataRepository.save(metadata));
    }

    public FileMetadataResponse getMetadata(String id, AuthenticatedUser actor) {
        FileMetadata metadata = findAndCheckReadAccess(id, actor);
        return toResponse(metadata);
    }

    public DownloadedFile download(String id, AuthenticatedUser actor) {
        FileMetadata metadata = findAndCheckReadAccess(id, actor);
        InputStream stream = storageProvider.load(metadata.getObjectKey());
        return new DownloadedFile(metadata, stream);
    }

    public void delete(String id, AuthenticatedUser actor) {
        FileMetadata metadata =
                fileMetadataRepository
                        .findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("File", id));
        boolean isOwner = actor.getUserId().equals(metadata.getOwnerId());
        boolean isAdmin =
                actor.getRoles().contains(PermissionEvaluationService.SUPER_ADMIN_ROLE_CODE);
        if (!isOwner && !isAdmin) {
            throw new ForbiddenException("You do not have permission to delete this file.");
        }
        storageProvider.delete(metadata.getObjectKey());
        fileMetadataRepository.delete(metadata);
    }

    private FileMetadata findAndCheckReadAccess(String id, AuthenticatedUser actor) {
        FileMetadata metadata =
                fileMetadataRepository
                        .findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("File", id));
        if (metadata.isPublic()) {
            return metadata;
        }
        boolean isOwner = actor.getUserId().equals(metadata.getOwnerId());
        boolean isAdmin =
                actor.getRoles().contains(PermissionEvaluationService.SUPER_ADMIN_ROLE_CODE);
        if (!isOwner && !isAdmin) {
            throw new ForbiddenException("You do not have permission to access this file.");
        }
        return metadata;
    }

    private FileMetadataResponse toResponse(FileMetadata metadata) {
        return new FileMetadataResponse(
                metadata.getId(),
                metadata.getOriginalFilename(),
                metadata.getContentType(),
                metadata.getSizeBytes(),
                metadata.getProvider(),
                metadata.getOwnerId(),
                metadata.isPublic(),
                metadata.getCreatedAt());
    }

    public record DownloadedFile(FileMetadata metadata, InputStream stream) {}
}
