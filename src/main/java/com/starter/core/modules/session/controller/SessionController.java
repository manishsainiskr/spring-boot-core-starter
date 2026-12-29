package com.starter.core.modules.session.controller;

import com.starter.core.common.constants.ApiConstants;
import com.starter.core.common.response.ApiResponse;
import com.starter.core.modules.auth.dto.response.SessionSummaryResponse;
import com.starter.core.modules.session.service.SessionService;
import com.starter.core.security.principal.AuthenticatedUser;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping({ApiConstants.ROUTE_SESSIONS, ApiConstants.ROUTE_AUTH_SESSIONS})
@RequiredArgsConstructor
public class SessionController {

    private final SessionService sessionService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<SessionSummaryResponse>>> listMySessions(
            @AuthenticationPrincipal AuthenticatedUser principal) {
        List<SessionSummaryResponse> sessions =
                sessionService.listUserSessions(principal.getUserId()).stream()
                        .map(
                                s ->
                                        new SessionSummaryResponse(
                                                s.getId(),
                                                s.getDeviceName(),
                                                s.getIpAddress(),
                                                s.getStatus().name(),
                                                s.getCreatedAt(),
                                                s.getLastUsedAt(),
                                                s.getExpiresAt(),
                                                s.getId().equals(principal.getSessionId())))
                        .toList();
        return ResponseEntity.ok(ApiResponse.ok(sessions));
    }

    @DeleteMapping("/{sessionId}")
    public ResponseEntity<ApiResponse<Void>> revokeSession(
            @PathVariable String sessionId, @AuthenticationPrincipal AuthenticatedUser principal) {
        sessionService.revokeSessionForUser(
                sessionId, principal.getUserId(), "USER_REVOKED_SESSION");
        return ResponseEntity.ok(ApiResponse.message("Session revoked"));
    }
}
