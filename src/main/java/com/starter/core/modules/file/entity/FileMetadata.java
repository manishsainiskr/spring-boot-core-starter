package com.starter.core.modules.file.entity;

import com.starter.core.infrastructure.mongodb.BaseDocument;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@Document(collection = "files")
public class FileMetadata extends BaseDocument {

    private String originalFilename;
    private String objectKey;
    private String contentType;
    private long sizeBytes;
    private String provider;
    private String ownerId;
    private boolean isPublic = false;
}
