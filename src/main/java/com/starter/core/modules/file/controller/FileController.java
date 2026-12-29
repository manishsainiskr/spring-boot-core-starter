package com.starter.core.modules.file.controller;

import com.starter.core.common.constants.ApiConstants;
import com.starter.core.common.response.ApiResponse;
import com.starter.core.modules.file.dto.response.FileMetadataResponse;
import com.starter.core.modules.file.service.FileStorageService;
import com.starter.core.security.principal.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping(ApiConstants.ROUTE_FILES)
@RequiredArgsConstructor
public class FileController {

    private final FileStorageService fileStorageService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('files.upload')")
    public ResponseEntity<ApiResponse<FileMetadataResponse>> upload(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal AuthenticatedUser actor) {
        FileMetadataResponse uploaded = fileStorageService.upload(file, actor);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(uploaded, "File uploaded successfully"));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('files.read')")
    public ResponseEntity<ApiResponse<FileMetadataResponse>> getMetadata(
            @PathVariable String id, @AuthenticationPrincipal AuthenticatedUser actor) {
        return ResponseEntity.ok(ApiResponse.ok(fileStorageService.getMetadata(id, actor)));
    }

    @GetMapping("/{id}/download")
    @PreAuthorize("hasAuthority('files.read')")
    public ResponseEntity<InputStreamResource> download(
            @PathVariable String id, @AuthenticationPrincipal AuthenticatedUser actor) {
        FileStorageService.DownloadedFile downloaded = fileStorageService.download(id, actor);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename(downloaded.metadata().getOriginalFilename())
                        .build());
        headers.setContentType(MediaType.parseMediaType(downloaded.metadata().getContentType()));
        headers.setContentLength(downloaded.metadata().getSizeBytes());
        return new ResponseEntity<>(
                new InputStreamResource(downloaded.stream()), headers, HttpStatus.OK);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('files.delete')")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable String id, @AuthenticationPrincipal AuthenticatedUser actor) {
        fileStorageService.delete(id, actor);
        return ResponseEntity.ok(ApiResponse.ok(null, "File deleted successfully"));
    }
}
