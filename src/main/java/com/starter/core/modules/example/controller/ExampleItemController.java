package com.starter.core.modules.example.controller;

import com.starter.core.common.constants.ApiConstants;
import com.starter.core.common.pagination.PageResponse;
import com.starter.core.common.response.ApiResponse;
import com.starter.core.modules.example.dto.request.CreateExampleItemRequest;
import com.starter.core.modules.example.dto.request.ExampleItemSearchRequest;
import com.starter.core.modules.example.dto.request.UpdateExampleItemRequest;
import com.starter.core.modules.example.dto.response.ExampleItemResponse;
import com.starter.core.modules.example.service.ExampleItemService;
import com.starter.core.security.principal.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiConstants.ROUTE_EXAMPLE_ITEMS)
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "app.features",
        name = "example-module",
        havingValue = "true",
        matchIfMissing = true)
public class ExampleItemController {

    private final ExampleItemService service;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<PageResponse<ExampleItemResponse>>> search(
            @Valid @ModelAttribute ExampleItemSearchRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(service.search(request)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<ExampleItemResponse>> getById(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(service.getById(id)));
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<ExampleItemResponse>> create(
            @Valid @RequestBody CreateExampleItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(service.create(request), "Example item created"));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<ExampleItemResponse>> update(
            @PathVariable String id, @Valid @RequestBody UpdateExampleItemRequest request) {
        return ResponseEntity.ok(
                ApiResponse.ok(service.update(id, request), "Example item updated"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable String id, @AuthenticationPrincipal AuthenticatedUser actor) {
        service.softDelete(id, actor.getUserId());
        return ResponseEntity.ok(ApiResponse.ok(null, "Example item deleted"));
    }
}
