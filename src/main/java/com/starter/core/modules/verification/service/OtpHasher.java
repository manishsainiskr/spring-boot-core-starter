package com.starter.core.modules.verification.service;

import com.starter.core.config.SecurityProperties;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
public class OtpHasher {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private final SecurityProperties securityProperties;

    public String hash(String target, String purpose, String rawOtp) {
        byte[] keyBytes = resolveSecretKey();
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(keyBytes, HMAC_ALGORITHM));
            String payload = target + "|" + purpose + "|" + rawOtp;
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Failed to compute OTP HMAC hash", ex);
        }
    }

    public boolean matches(String target, String purpose, String rawOtp, String expectedHash) {
        if (!StringUtils.hasText(rawOtp) || !StringUtils.hasText(expectedHash)) {
            return false;
        }
        String computed = hash(target, purpose, rawOtp);
        return MessageDigest.isEqual(
                computed.getBytes(StandardCharsets.UTF_8),
                expectedHash.getBytes(StandardCharsets.UTF_8));
    }

    private byte[] resolveSecretKey() {
        String otpSecret = securityProperties.getOtp().getHmacSecret();
        if (StringUtils.hasText(otpSecret)) {
            return otpSecret.getBytes(StandardCharsets.UTF_8);
        }
        String jwtSecret = securityProperties.getJwt().getHmacSecret();
        if (StringUtils.hasText(jwtSecret)) {
            return jwtSecret.getBytes(StandardCharsets.UTF_8);
        }
        return "dev-only-otp-hmac-secret".getBytes(StandardCharsets.UTF_8);
    }
}
