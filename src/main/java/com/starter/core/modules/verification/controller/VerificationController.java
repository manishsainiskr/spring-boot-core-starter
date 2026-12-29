package com.starter.core.modules.verification.controller;

import com.starter.core.common.constants.ApiConstants;
import com.starter.core.common.response.ApiResponse;
import com.starter.core.modules.verification.dto.request.RequestOtpRequest;
import com.starter.core.modules.verification.dto.request.VerifyOtpRequest;
import com.starter.core.modules.verification.dto.response.OtpDispatchResponse;
import com.starter.core.modules.verification.dto.response.OtpVerifyResponse;
import com.starter.core.modules.verification.service.VerificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * OTP verification endpoints. Responses are intentionally generic to prevent account enumeration,
 * and raw OTP codes are never returned in HTTP responses.
 */
@RestController
@RequestMapping(ApiConstants.ROUTE_VERIFICATION_OTP)
@RequiredArgsConstructor
public class VerificationController {

    private final VerificationService verificationService;

    @PostMapping("/request")
    public ResponseEntity<ApiResponse<OtpDispatchResponse>> requestOtp(
            @Valid @RequestBody RequestOtpRequest request) {
        VerificationService.IssuedOtp issued =
                verificationService.issueOtp(request.target(), request.purpose());
        OtpDispatchResponse response =
                new OtpDispatchResponse(
                        "If the target is eligible, a verification code has been dispatched.",
                        issued.expiresInSeconds(),
                        issued.resendCooldownSeconds());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PostMapping("/verify")
    public ResponseEntity<ApiResponse<OtpVerifyResponse>> verifyOtp(
            @Valid @RequestBody VerifyOtpRequest request) {
        verificationService.verifyOtp(request.target(), request.purpose(), request.code());
        return ResponseEntity.ok(
                ApiResponse.ok(new OtpVerifyResponse(true, "Verification successful.")));
    }
}
