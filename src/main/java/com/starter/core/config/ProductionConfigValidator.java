package com.starter.core.config;

import jakarta.annotation.PostConstruct;
import java.util.Arrays;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Enforces fail-closed security and configuration invariants when running with the "prod" profile.
 */
@Component
@RequiredArgsConstructor
public class ProductionConfigValidator {

    private final Environment environment;
    private final AppProperties appProperties;
    private final SecurityProperties securityProperties;
    private final FeatureFlagsProperties featureFlags;

    @PostConstruct
    public void validateProductionSettings() {
        List<String> activeProfiles = Arrays.asList(environment.getActiveProfiles());
        if (!activeProfiles.contains("prod")) {
            return;
        }

        boolean hasHmac =
                StringUtils.hasText(securityProperties.getJwt().getHmacSecret())
                        && securityProperties.getJwt().getHmacSecret().length() >= 32
                        && !securityProperties.getJwt().getHmacSecret().startsWith("change-me");
        boolean hasRsa =
                StringUtils.hasText(securityProperties.getJwt().getRsaPrivateKeyPem())
                        && StringUtils.hasText(securityProperties.getJwt().getRsaPublicKeyPem());

        if (!hasHmac && !hasRsa) {
            throw new IllegalStateException(
                    "Production startup blocked: JWT signing key/secret must be configured without dev placeholders.");
        }

        if (!securityProperties.getCookie().isSecure()) {
            throw new IllegalStateException(
                    "Production startup blocked: app.security.cookie.secure must be true in prod.");
        }

        if (appProperties.getCors().getAllowedOrigins().contains("*")) {
            throw new IllegalStateException(
                    "Production startup blocked: wildcard CORS origin '*' is forbidden with credentials.");
        }

        if (securityProperties.getBff().isEnabled()
                && !StringUtils.hasText(securityProperties.getBff().getServiceSecret())) {
            throw new IllegalStateException(
                    "Production startup blocked: app.security.bff.service-secret is required when BFF is enabled.");
        }

        if (!StringUtils.hasText(securityProperties.getOtp().getHmacSecret())
                || securityProperties.getOtp().getHmacSecret().startsWith("change-me")) {
            throw new IllegalStateException(
                    "Production startup blocked: app.security.otp.hmac-secret must be configured securely in prod.");
        }

        if (featureFlags.isMultiTenancy()) {
            throw new IllegalStateException(
                    "Production startup blocked: multi-tenancy is experimental and disabled by default in prod.");
        }

        if (!appProperties.getMongo().isTransactionsEnabled()) {
            throw new IllegalStateException(
                    "Production startup blocked: MongoDB replica-set transactions must be enabled in prod.");
        }
    }
}
