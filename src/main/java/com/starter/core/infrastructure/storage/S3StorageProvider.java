package com.starter.core.infrastructure.storage;

import com.starter.core.common.exception.StorageException;
import com.starter.core.config.AppProperties;
import java.io.InputStream;
import java.time.Duration;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

@Component("s3StorageProvider")
@ConditionalOnProperty(prefix = "app.features", name = "s3-storage", havingValue = "true")
public class S3StorageProvider implements StorageProvider {

    private final AppProperties appProperties;
    private final S3Client s3Client;
    private final S3Presigner s3Presigner;

    public S3StorageProvider(AppProperties appProperties) {
        this.appProperties = appProperties;
        Region region = Region.of(appProperties.getStorage().getS3Region());
        this.s3Client = S3Client.builder().region(region).build();
        this.s3Presigner = S3Presigner.builder().region(region).build();
    }

    @Override
    public StoredObject store(String objectKey, InputStream data, long size, String contentType) {
        try {
            PutObjectRequest request =
                    PutObjectRequest.builder()
                            .bucket(appProperties.getStorage().getS3Bucket())
                            .key(objectKey)
                            .contentType(contentType)
                            .contentLength(size)
                            .build();
            s3Client.putObject(request, RequestBody.fromInputStream(data, size));
            return new StoredObject(objectKey, "s3", size);
        } catch (Exception ex) {
            throw new StorageException("Failed to upload file to S3.", ex);
        }
    }

    @Override
    public InputStream load(String objectKey) {
        try {
            GetObjectRequest request =
                    GetObjectRequest.builder()
                            .bucket(appProperties.getStorage().getS3Bucket())
                            .key(objectKey)
                            .build();
            return s3Client.getObject(request);
        } catch (Exception ex) {
            throw new StorageException("Failed to download file from S3.", ex);
        }
    }

    @Override
    public void delete(String objectKey) {
        try {
            DeleteObjectRequest request =
                    DeleteObjectRequest.builder()
                            .bucket(appProperties.getStorage().getS3Bucket())
                            .key(objectKey)
                            .build();
            s3Client.deleteObject(request);
        } catch (Exception ex) {
            throw new StorageException("Failed to delete file from S3.", ex);
        }
    }

    @Override
    public Optional<String> generatePresignedUrl(String objectKey, Duration ttl) {
        GetObjectRequest getObjectRequest =
                GetObjectRequest.builder()
                        .bucket(appProperties.getStorage().getS3Bucket())
                        .key(objectKey)
                        .build();
        GetObjectPresignRequest presignRequest =
                GetObjectPresignRequest.builder()
                        .signatureDuration(ttl)
                        .getObjectRequest(getObjectRequest)
                        .build();
        return Optional.of(s3Presigner.presignGetObject(presignRequest).url().toString());
    }
}
