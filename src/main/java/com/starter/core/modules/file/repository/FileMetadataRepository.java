package com.starter.core.modules.file.repository;

import com.starter.core.modules.file.entity.FileMetadata;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface FileMetadataRepository extends MongoRepository<FileMetadata, String> {
    List<FileMetadata> findByOwnerIdOrderByCreatedAtDesc(String ownerId);
}
