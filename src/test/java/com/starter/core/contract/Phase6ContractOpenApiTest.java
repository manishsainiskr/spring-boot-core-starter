package com.starter.core.contract;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.starter.core.common.exception.GlobalExceptionHandler;
import com.starter.core.common.pagination.PageResponse;
import com.starter.core.common.response.ApiErrorResponse;
import com.starter.core.common.response.FieldErrorItem;
import com.starter.core.config.AppProperties;
import com.starter.core.config.OpenApiConfig;
import com.starter.core.config.SecurityProperties;
import com.starter.core.modules.auth.controller.AuthController;
import com.starter.core.modules.auth.controller.AuthCookieHelper;
import com.starter.core.modules.auth.controller.BffAuthController;
import com.starter.core.modules.auth.dto.response.AuthUserResponse;
import com.starter.core.modules.auth.service.AuthService;
import com.starter.core.modules.health.HealthController;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class Phase6ContractOpenApiTest {

    @Test
    void openApiConfigDefinesJwtAndCookieSchemesAndProdDisablesSwagger() throws Exception {
        AppProperties appProps = new AppProperties();
        SecurityProperties secProps = new SecurityProperties();
        OpenApiConfig config = new OpenApiConfig(appProps, secProps);

        OpenAPI openApi = config.coreStarterOpenApi();
        assertThat(openApi.getInfo().getTitle()).contains("spring-boot-core-starter");
        assertThat(openApi.getComponents().getSecuritySchemes())
                .containsKeys(
                        OpenApiConfig.BEARER_AUTH_SCHEME, OpenApiConfig.REFRESH_COOKIE_SCHEME);
        assertThat(
                        openApi.getComponents()
                                .getSecuritySchemes()
                                .get(OpenApiConfig.BEARER_AUTH_SCHEME)
                                .getType())
                .isEqualTo(SecurityScheme.Type.HTTP);
        assertThat(
                        openApi.getComponents()
                                .getSecuritySchemes()
                                .get(OpenApiConfig.REFRESH_COOKIE_SCHEME)
                                .getIn())
                .isEqualTo(SecurityScheme.In.COOKIE);

        String prodYaml = Files.readString(Path.of("src/main/resources/application-prod.yml"));
        assertThat(prodYaml).contains("FEATURE_SWAGGER:false");
    }

    @Test
    void nextJsBffAndReactAdminSpaAuthContractsMatchMatrix() throws Exception {
        AuthService authService = mock(AuthService.class);
        AuthUserResponse user =
                new AuthUserResponse(
                        "u1",
                        "admin@example.com",
                        "Admin User",
                        null,
                        List.of("SUPER_ADMIN"),
                        List.of("users.read"),
                        null);
        AuthService.AuthIssueResult issueResult =
                new AuthService.AuthIssueResult(user, "access-jwt", "raw-refresh-token", 900L);

        when(authService.login(any(), any(), any(), any())).thenReturn(issueResult);

        MockMvc bffMvc =
                MockMvcBuilders.standaloneSetup(new BffAuthController(authService)).build();
        bffMvc.perform(
                        post("/api/v1/auth/bff/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"email":"admin@example.com","password":"Password123!"}
                                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").value("access-jwt"))
                .andExpect(jsonPath("$.data.refreshToken").value("raw-refresh-token"))
                .andExpect(jsonPath("$.data.user.roles[0]").value("SUPER_ADMIN"))
                .andExpect(jsonPath("$.data.user.permissions[0]").value("users.read"));

        SecurityProperties secProps = new SecurityProperties();
        MockMvc spaMvc =
                MockMvcBuilders.standaloneSetup(
                                new AuthController(authService, new AuthCookieHelper(secProps)))
                        .build();
        spaMvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"email":"admin@example.com","password":"Password123!"}
                                        """))
                .andExpect(status().isOk())
                .andExpect(
                        header().string(
                                        "Set-Cookie",
                                        org.hamcrest.Matchers.containsString("HttpOnly")))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").value("access-jwt"))
                .andExpect(jsonPath("$.data.refreshToken").doesNotExist());
    }

    @Test
    void paginationErrorAndHealthContractsMatchFrontendAdapters() throws Exception {
        PageResponse<String> page =
                PageResponse.from(new PageImpl<>(List.of("a", "b"), PageRequest.of(0, 10), 2));
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        String pageJson = mapper.writeValueAsString(page);
        assertThat(pageJson)
                .contains("\"number\":0")
                .contains("\"size\":10")
                .contains("\"totalElements\":2")
                .contains("\"first\":true")
                .contains("\"last\":true");

        ApiErrorResponse err =
                ApiErrorResponse.of(
                        400,
                        "VALIDATION_ERROR",
                        "Validation failed",
                        List.of(new FieldErrorItem("email", "must be valid", "Email")));
        String errJson = mapper.writeValueAsString(err);
        assertThat(errJson)
                .contains("\"success\":false")
                .contains("\"status\":400")
                .contains("\"fieldErrors\"")
                .contains("\"field\":\"email\"");

        MockMvc healthMvc =
                MockMvcBuilders.standaloneSetup(new HealthController())
                        .setControllerAdvice(new GlobalExceptionHandler())
                        .build();
        healthMvc
                .perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.timestamp").exists());
    }
}
