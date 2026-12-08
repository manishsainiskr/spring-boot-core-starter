package com.starter.core.modules.verification.service;

import com.starter.core.common.exception.BusinessException;
import com.starter.core.common.exception.ErrorCode;
import com.starter.core.common.exception.RateLimitExceededException;
import com.starter.core.config.SecurityProperties;
import com.starter.core.modules.verification.entity.VerificationToken;
import com.starter.core.modules.verification.enums.VerificationPurpose;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class VerificationService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final VerificationStore verificationStore;
    private final OtpHasher otpHasher;
    private final SecurityProperties securityProperties;

    public IssuedOtp issueOtp(String rawTarget, VerificationPurpose purpose) {
        String target = normalizeTarget(rawTarget);
        Instant now = Instant.now();
        SecurityProperties.Otp otpCfg = securityProperties.getOtp();

        verificationStore
                .findLatestActive(target, purpose)
                .ifPresent(
                        existing -> {
                            if (existing.getResendAvailableAt() != null
                                    && existing.getResendAvailableAt().isAfter(now)) {
                                long retryAfter =
                                        Math.max(
                                                1L,
                                                Duration.between(
                                                                now,
                                                                existing.getResendAvailableAt())
                                                        .getSeconds());
                                throw new RateLimitExceededException(
                                        "Please wait before requesting another verification code.",
                                        retryAfter);
                            }
                        });

        verificationStore.invalidateActive(target, purpose, now);

        String rawOtp = String.format(Locale.ROOT, "%06d", SECURE_RANDOM.nextInt(1_000_000));
        String otpHash = otpHasher.hash(target, purpose.name(), rawOtp);

        VerificationToken token = new VerificationToken();
        token.setTarget(target);
        token.setPurpose(purpose);
        token.setOtpHash(otpHash);
        token.setExpiresAt(now.plusSeconds(otpCfg.getTtlSeconds()));
        token.setLastSentAt(now);
        token.setResendAvailableAt(now.plusSeconds(otpCfg.getResendCooldownSeconds()));
        token.setAttempts(0);
        token.setMaxAttempts(otpCfg.getMaxAttempts());

        verificationStore.save(token);
        log.debug(
                "Issued verification OTP for purpose={} ttl={}s", purpose, otpCfg.getTtlSeconds());

        return new IssuedOtp(
                target, purpose, rawOtp, otpCfg.getTtlSeconds(), otpCfg.getResendCooldownSeconds());
    }

    public void verifyOtp(String rawTarget, VerificationPurpose purpose, String rawCode) {
        String target = normalizeTarget(rawTarget);
        Instant now = Instant.now();

        VerificationToken token =
                verificationStore
                        .findLatestActive(target, purpose)
                        .orElseThrow(
                                () ->
                                        new BusinessException(
                                                ErrorCode.VALIDATION_ERROR,
                                                "Invalid or expired verification code."));

        if (token.getExpiresAt() == null || token.getExpiresAt().isBefore(now)) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_ERROR, "Invalid or expired verification code.");
        }

        if (token.getAttempts() >= token.getMaxAttempts()) {
            throw new BusinessException(
                    ErrorCode.RATE_LIMIT_EXCEEDED,
                    "Maximum verification attempts exceeded. Please request a new code.");
        }

        if (!otpHasher.matches(target, purpose.name(), rawCode, token.getOtpHash())) {
            verificationStore.incrementAttempts(token.getId());
            throw new BusinessException(
                    ErrorCode.VALIDATION_ERROR, "Invalid or expired verification code.");
        }

        boolean consumed = verificationStore.consumeAtomically(token.getId(), now);
        if (!consumed) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_ERROR, "Verification code has already been used.");
        }
    }

    private String normalizeTarget(String target) {
        return target.trim().toLowerCase(Locale.ROOT);
    }

    public record IssuedOtp(
            String target,
            VerificationPurpose purpose,
            String rawOtp,
            long expiresInSeconds,
            long resendCooldownSeconds) {}
}
