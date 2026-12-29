package com.starter.core.modules.notification.controller;

import com.starter.core.common.constants.ApiConstants;
import com.starter.core.common.pagination.PageRequestDto;
import com.starter.core.common.pagination.PageResponse;
import com.starter.core.common.response.ApiResponse;
import com.starter.core.config.AppProperties;
import com.starter.core.modules.notification.dto.response.NotificationResponse;
import com.starter.core.modules.notification.service.NotificationService;
import com.starter.core.security.principal.AuthenticatedUser;
import jakarta.validation.Valid;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiConstants.ROUTE_NOTIFICATIONS)
@RequiredArgsConstructor
public class NotificationController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("createdAt", "read");

    private final NotificationService notificationService;
    private final AppProperties appProperties;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<NotificationResponse>>> listMyNotifications(
            @Valid @ModelAttribute PageRequestDto pageRequest,
            @AuthenticationPrincipal AuthenticatedUser user) {
        Pageable pageable =
                pageRequest.toPageable(
                        appProperties.getPagination().getMaxPageSize(), ALLOWED_SORT_FIELDS);
        return ResponseEntity.ok(
                ApiResponse.ok(notificationService.listForUser(user.getUserId(), pageable)));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<ApiResponse<Map<String, Long>>> unreadCount(
            @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(
                ApiResponse.ok(Map.of("count", notificationService.unreadCount(user.getUserId()))));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<ApiResponse<NotificationResponse>> markRead(
            @PathVariable String id, @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(
                ApiResponse.ok(notificationService.markAsRead(id, user.getUserId())));
    }

    @PostMapping("/read-all")
    public ResponseEntity<ApiResponse<Map<String, Long>>> markAllRead(
            @AuthenticationPrincipal AuthenticatedUser user) {
        long updated = notificationService.markAllAsRead(user.getUserId());
        return ResponseEntity.ok(ApiResponse.ok(Map.of("updated", updated)));
    }
}
