package com.starter.core.modules.auth.controller;

import com.starter.core.common.constants.ApiConstants;
import com.starter.core.common.response.ApiResponse;
import com.starter.core.modules.auth.dto.request.BffRefreshRequest;
import com.starter.core.modules.auth.dto.request.LoginRequest;
import com.starter.core.modules.auth.dto.request.RegisterRequest;
import com.starter.core.modules.auth.dto.response.AuthResponse;
import com.starter.core.modules.auth.dto.response.TokenRefreshResponse;
import com.starter.core.modules.auth.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Server-to-server BFF authentication endpoints protected by BffServiceAuthenticationFilter. */
@RestController
@RequestMapping(ApiConstants.ROUTE_AUTH_BFF)
@RequiredArgsConstructor
public class BffAuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        AuthService.AuthIssueResult issued =
                authService.login(
                        request,
                        "Next.js BFF",
                        httpRequest.getHeader("User-Agent"),
                        httpRequest.getRemoteAddr());
        return ResponseEntity.ok(ApiResponse.ok(issued.toBffResponse(), "BFF login successful"));
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(
            @Valid @RequestBody RegisterRequest request, HttpServletRequest httpRequest) {
        AuthService.AuthIssueResult issued =
                authService.register(
                        request,
                        "Next.js BFF",
                        httpRequest.getHeader("User-Agent"),
                        httpRequest.getRemoteAddr());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(issued.toBffResponse(), "BFF registration successful"));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<TokenRefreshResponse>> refresh(
            @Valid @RequestBody BffRefreshRequest request, HttpServletRequest httpRequest) {
        AuthService.RefreshIssueResult refreshed =
                authService.refresh(request.refreshToken(), httpRequest.getRemoteAddr());
        return ResponseEntity.ok(ApiResponse.ok(refreshed.toBffResponse(), "BFF token refreshed"));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(@Valid @RequestBody BffRefreshRequest request) {
        authService.logout(request.refreshToken(), null);
        return ResponseEntity.ok(ApiResponse.message("BFF session logged out"));
    }
}
