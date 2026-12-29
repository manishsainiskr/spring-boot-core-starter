package com.starter.core.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "app.security")
public class SecurityProperties {

    @Valid @NotNull private Jwt jwt = new Jwt();
    @Valid @NotNull private Cookie cookie = new Cookie();
    @Valid @NotNull private Bff bff = new Bff();
    @Valid @NotNull private RateLimit rateLimit = new RateLimit();
    @Valid @NotNull private Otp otp = new Otp();
    @Valid @NotNull private BootstrapAdmin bootstrapAdmin = new BootstrapAdmin();
    private List<String> trustedProxies = new ArrayList<>();

    @Getter
    @Setter
    public static class Jwt {
        @NotBlank private String issuer = "spring-boot-core-starter";
        @NotBlank private String audience = "starter-clients";
        private String keyId = "key-1";
        private String hmacSecret = "";
        private String rsaPublicKeyPem = "";
        private String rsaPrivateKeyPem = "";

        @Min(60)
        private long accessExpirationSeconds = 900L;

        @Min(300)
        private long refreshExpirationSeconds = 604800L;

        @Min(60)
        private long idleTimeoutSeconds = 86400L;

        @Min(1)
        private int maxSessionsPerUser = 5;
    }

    @Getter
    @Setter
    public static class Cookie {
        @NotBlank private String refreshCookieName = "refresh_token";
        @NotBlank private String refreshCookiePath = "/api/v1/auth";
        private boolean secure = false;
        private boolean httpOnly = true;
        @NotBlank private String sameSite = "Lax";
        private String domain = "";
    }

    @Getter
    @Setter
    public static class Bff {
        private boolean enabled = false;
        private String serviceId = "nextjs-bff";
        private String serviceSecret = "";
    }

    @Getter
    @Setter
    public static class RateLimit {
        private boolean enabled = true;
        private boolean failClosedOnStoreUnavailable = true;
        private int loginMaxAttempts = 10;
        private int loginWindowSeconds = 60;
        private int otpMaxAttempts = 5;
        private int otpWindowSeconds = 300;
        private int apiMaxRequests = 120;
        private int apiWindowSeconds = 60;

        @Min(100)
        private int inMemoryEvictionThreshold = 10_000;
        @Min(100) private int inMemoryEvictionThreshold = 10_000;
    }

    @Getter
    @Setter
    public static class Otp {
        private String hmacSecret = "";

        @Min(60)
        private long ttlSeconds = 300L;

        @Min(1)
        private int maxAttempts = 5;

        @Min(10)
        private long resendCooldownSeconds = 60L;
    }

    @Getter
    @Setter
    public static class BootstrapAdmin {
        private boolean enabled = false;
        private String email = "";
        private String password = "";
        private String firstName = "System";
        private String lastName = "Administrator";
    }
}
