package com.starter.core.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "app.features",
        name = "swagger",
        havingValue = "true",
        matchIfMissing = true)
public class OpenApiConfig {

    public static final String BEARER_AUTH_SCHEME = "bearerAuth";
    public static final String REFRESH_COOKIE_SCHEME = "refreshCookie";

    private final AppProperties appProperties;
    private final SecurityProperties securityProperties;

    @Bean
    public OpenAPI coreStarterOpenApi() {
        return new OpenAPI()
                .info(
                        new Info()
                                .title(appProperties.getName() + " API")
                                .version(appProperties.getApiVersion())
                                .description(
                                        "Enterprise-grade Spring Boot + MongoDB REST API starter"
                                                + " compatible with nextjs-core-starter (BFF) and"
                                                + " react-admin-starter (SPA)."))
                .servers(List.of(new Server().url("/").description("Default Server")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH_SCHEME))
                .components(
                        new Components()
                                .addSecuritySchemes(
                                        BEARER_AUTH_SCHEME,
                                        new SecurityScheme()
                                                .name("Authorization")
                                                .type(SecurityScheme.Type.HTTP)
                                                .scheme("bearer")
                                                .bearerFormat("JWT"))
                                .addSecuritySchemes(
                                        REFRESH_COOKIE_SCHEME,
                                        new SecurityScheme()
                                                .name(
                                                        securityProperties
                                                                .getCookie()
                                                                .getRefreshCookieName())
                                                .type(SecurityScheme.Type.APIKEY)
                                                .in(SecurityScheme.In.COOKIE)));
    }
}
