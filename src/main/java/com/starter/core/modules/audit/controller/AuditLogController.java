package com.starter.core.modules.audit.controller;

import com.starter.core.common.constants.ApiConstants;
import com.starter.core.common.pagination.PageRequestDto;
import com.starter.core.common.pagination.PageResponse;
import com.starter.core.common.response.ApiResponse;
import com.starter.core.config.AppProperties;
import com.starter.core.modules.audit.entity.AuditLog;
import com.starter.core.modules.audit.service.AuditLogService;
import jakarta.validation.Valid;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiConstants.ROUTE_AUDIT_LOGS)
@RequiredArgsConstructor
public class AuditLogController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("timestamp", "action", "status");

    private final AuditLogService auditLogService;
    private final AppProperties appProperties;

    @GetMapping
    @PreAuthorize("hasAuthority('audit-logs.read')")
    public ResponseEntity<ApiResponse<PageResponse<AuditLog>>> listAuditLogs(
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String actorId,
            @RequestParam(required = false) String resourceType,
            @Valid @ModelAttribute PageRequestDto pageRequest) {
        Pageable pageable =
                pageRequest.toPageable(
                        appProperties.getPagination().getMaxPageSize(), ALLOWED_SORT_FIELDS);
        return ResponseEntity.ok(
                ApiResponse.ok(auditLogService.query(action, actorId, resourceType, pageable)));
    }
}
