package com.starter.core.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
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
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    @NotBlank private String name = "spring-boot-core-starter";
    @NotBlank private String apiVersion = "v1";
    @NotBlank private String defaultTimezone = "UTC";
    @NotBlank private String defaultLocale = "en";

    @Valid @NotNull private Pagination pagination = new Pagination();
    @Valid @NotNull private Mongo mongo = new Mongo();
    @Valid @NotNull private Cors cors = new Cors();
    @Valid @NotNull private Storage storage = new Storage();
    @Valid @NotNull private Realtime realtime = new Realtime();

    @Getter
    @Setter
    public static class Pagination {
        @Min(1)
        @Max(100)
        private int defaultPageSize = 20;

        @Min(1)
        @Max(500)
        private int maxPageSize = 100;
    }

    @Getter
    @Setter
    public static class Mongo {
        private boolean transactionsEnabled = false;
        private boolean autoIndexCreation = false;
        private boolean migrationsEnabled = true;
    }

    @Getter
    @Setter
    public static class Cors {
        private List<String> allowedOrigins =
                new ArrayList<>(List.of("http://localhost:3000", "http://localhost:5173"));
        private List<String> allowedMethods =
                new ArrayList<>(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        private List<String> allowedHeaders = new ArrayList<>(List.of("*"));
        private List<String> exposedHeaders = new ArrayList<>(List.of("X-Correlation-ID"));
        private boolean allowCredentials = true;
        private long maxAgeSeconds = 3600L;
    }

    @Getter
    @Setter
    public static class Storage {
        @NotBlank private String provider = "local";
        @NotBlank private String localBasePath = "./uploads";
        private long maxFileSizeBytes = 10 * 1024 * 1024;
        private List<String> allowedMimeTypes =
                new ArrayList<>(
                        List.of(
                                "image/png",
                                "image/jpeg",
                                "image/webp",
                                "application/pdf",
                                "text/plain"));
        private String s3Bucket = "";
        private String s3Region = "us-east-1";
        private long presignedUrlTtlSeconds = 300L;
    }

    @Getter
    @Setter
    public static class Realtime {
        private List<String> allowedOrigins =
                new ArrayList<>(List.of("http://localhost:3000", "http://localhost:5173"));
        private long heartbeatIntervalMs = 25000L;
    }
}
