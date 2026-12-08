package com.starter.core.infrastructure.storage;

import com.starter.core.common.exception.BadRequestException;
import com.starter.core.config.AppProperties;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
public class FileSecurityValidator {

    private final AppProperties appProperties;

    public String sanitizeFilename(String originalFilename) {
        if (!StringUtils.hasText(originalFilename)) {
            throw new BadRequestException("Filename must not be blank.");
        }
        if (originalFilename.contains("..") || originalFilename.contains("\0")) {
            throw new BadRequestException("Invalid filename.");
        }
        String stripped = originalFilename.replace("\\", "/");
        int lastSlash = stripped.lastIndexOf('/');
        String baseName = lastSlash >= 0 ? stripped.substring(lastSlash + 1) : stripped;
        if (!StringUtils.hasText(baseName)) {
            throw new BadRequestException("Invalid filename.");
        }
        return baseName.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    public void validateFile(String contentType, long sizeBytes, byte[] headerBytes) {
        AppProperties.Storage storage = appProperties.getStorage();
        if (sizeBytes <= 0 || sizeBytes > storage.getMaxFileSizeBytes()) {
            throw new BadRequestException(
                    "File size must be between 1 byte and "
                            + storage.getMaxFileSizeBytes()
                            + " bytes.");
        }
        String normalizedMime =
                contentType != null ? contentType.trim().toLowerCase(Locale.ROOT) : "";
        if (!storage.getAllowedMimeTypes().contains(normalizedMime)) {
            throw new BadRequestException("Unsupported file MIME type: " + normalizedMime);
        }
        if (isExecutableHeader(headerBytes)) {
            throw new BadRequestException("Executable file signatures are not permitted.");
        }
        if (!matchesMagicBytes(normalizedMime, headerBytes)) {
            throw new BadRequestException(
                    "File content does not match declared MIME type: " + normalizedMime);
        }
    }

    private boolean isExecutableHeader(byte[] bytes) {
        if (bytes.length >= 2 && bytes[0] == 'M' && bytes[1] == 'Z') {
            return true;
        }
        if (bytes.length >= 4
                && bytes[0] == 0x7F
                && bytes[1] == 'E'
                && bytes[2] == 'L'
                && bytes[3] == 'F') {
            return true;
        }
        return bytes.length >= 2 && bytes[0] == '#' && bytes[1] == '!';
    }

    private boolean matchesMagicBytes(String mimeType, byte[] bytes) {
        return switch (mimeType) {
            case "image/png" ->
                    bytes.length >= 4
                            && (bytes[0] & 0xFF) == 0x89
                            && bytes[1] == 'P'
                            && bytes[2] == 'N'
                            && bytes[3] == 'G';
            case "image/jpeg" ->
                    bytes.length >= 3
                            && (bytes[0] & 0xFF) == 0xFF
                            && (bytes[1] & 0xFF) == 0xD8
                            && (bytes[2] & 0xFF) == 0xFF;
            case "image/webp" ->
                    bytes.length >= 12
                            && "RIFF".equals(new String(bytes, 0, 4, StandardCharsets.US_ASCII))
                            && "WEBP".equals(new String(bytes, 8, 4, StandardCharsets.US_ASCII));
            case "application/pdf" ->
                    bytes.length >= 5
                            && "%PDF-".equals(new String(bytes, 0, 5, StandardCharsets.US_ASCII));
            case "text/plain" -> true;
            default -> true;
        };
    }
}
