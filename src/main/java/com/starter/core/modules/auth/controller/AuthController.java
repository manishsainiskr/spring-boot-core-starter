package com.starter.core.modules.auth.controller;

import com.starter.core.common.constants.ApiConstants;
import com.starter.core.common.response.ApiResponse;
import com.starter.core.modules.auth.dto.request.ChangePasswordRequest;
import com.starter.core.modules.auth.dto.request.LoginRequest;
import com.starter.core.modules.auth.dto.request.RegisterRequest;
import com.starter.core.modules.auth.dto.response.AuthResponse;
import com.starter.core.modules.auth.dto.response.AuthUserResponse;
import com.starter.core.modules.auth.dto.response.TokenRefreshResponse;
import com.starter.core.modules.auth.service.AuthService;
import com.starter.core.security.principal.AuthenticatedUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Browser SPA authentication endpoints. Refresh tokens are exclusively transported via HttpOnly
 * cookies and are never exposed in JSON responses.
 */
@RestController
@RequestMapping(ApiConstants.ROUTE_AUTH)
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final AuthCookieHelper cookieHelper;

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        AuthService.AuthIssueResult issued =
                authService.login(
                        request,
                        httpRequest.getHeader("X-Device-Name"),
                        httpRequest.getHeader("User-Agent"),
                        httpRequest.getRemoteAddr());
        cookieHelper.writeRefreshCookie(httpResponse, issued.rawRefreshToken());
        return ResponseEntity.ok(ApiResponse.ok(issued.toSpaResponse(), "Login successful"));
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        AuthService.AuthIssueResult issued =
                authService.register(
                        request,
                        httpRequest.getHeader("X-Device-Name"),
                        httpRequest.getHeader("User-Agent"),
                        httpRequest.getRemoteAddr());
        cookieHelper.writeRefreshCookie(httpResponse, issued.rawRefreshToken());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(issued.toSpaResponse(), "Registration successful"));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<TokenRefreshResponse>> refresh(
            HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        String rawRefreshToken = cookieHelper.readRefreshCookie(httpRequest);
        AuthService.RefreshIssueResult refreshed =
                authService.refresh(rawRefreshToken, httpRequest.getRemoteAddr());
        cookieHelper.writeRefreshCookie(httpResponse, refreshed.rawRefreshToken());
        return ResponseEntity.ok(
                ApiResponse.ok(refreshed.toSpaResponse(), "Token refreshed successfully"));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            @AuthenticationPrincipal AuthenticatedUser principal,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        String rawRefreshToken = cookieHelper.readRefreshCookie(httpRequest);
        authService.logout(rawRefreshToken, principal);
        cookieHelper.clearRefreshCookie(httpResponse);
        return ResponseEntity.ok(ApiResponse.message("Logged out successfully"));
    }

    @PostMapping("/logout-all")
    public ResponseEntity<ApiResponse<Void>> logoutAll(
            @AuthenticationPrincipal AuthenticatedUser principal,
            HttpServletResponse httpResponse) {
        authService.logoutAll(principal);
        cookieHelper.clearRefreshCookie(httpResponse);
        return ResponseEntity.ok(ApiResponse.message("All sessions revoked successfully"));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<AuthUserResponse>> me(
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(ApiResponse.ok(authService.toAuthUserResponse(principal)));
    }

    @GetMapping("/session")
    public ResponseEntity<ApiResponse<Map<String, Object>>> session(
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(
                ApiResponse.ok(
                        Map.of(
                                "authenticated",
                                principal != null,
                                "sessionId",
                                principal != null ? principal.getSessionId() : "",
                                "user",
                                principal != null
                                        ? authService.toAuthUserResponse(principal)
                                        : null)));
    }

    @PostMapping("/change-password")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody ChangePasswordRequest request,
            HttpServletResponse httpResponse) {
        authService.changePassword(principal, request);
        cookieHelper.clearRefreshCookie(httpResponse);
        return ResponseEntity.ok(ApiResponse.message("Password changed and all sessions revoked"));
    }
}
