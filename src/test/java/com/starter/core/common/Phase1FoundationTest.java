package com.starter.core.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.starter.core.common.exception.GlobalExceptionHandler;
import com.starter.core.common.exception.ResourceNotFoundException;
import com.starter.core.common.pagination.PageResponse;
import com.starter.core.common.response.ApiErrorResponse;
import com.starter.core.common.response.ApiResponse;
import com.starter.core.common.util.SensitiveDataMasker;
import com.starter.core.common.validation.ValidObjectIdValidator;
import com.starter.core.common.validation.ValidPasswordValidator;
import com.starter.core.config.AppProperties;
import com.starter.core.config.FeatureFlagsProperties;
import com.starter.core.config.ProductionConfigValidator;
import com.starter.core.config.SecurityProperties;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.mock.env.MockEnvironment;

class Phase1FoundationTest {

    @Test
    void apiResponseAndPageResponseMatchFrontendContracts() {
        var page = new PageImpl<>(List.of("a", "b"), PageRequest.of(0, 2), 5);
        PageResponse<String> pageResponse = PageResponse.from(page);
        ApiResponse<PageResponse<String>> envelope = ApiResponse.ok(pageResponse, "Fetched");

        assertThat(envelope.success()).isTrue();
        assertThat(envelope.data().number()).isZero();
        assertThat(envelope.data().size()).isEqualTo(2);
        assertThat(envelope.data().totalElements()).isEqualTo(5);
        assertThat(envelope.data().totalPages()).isEqualTo(3);
        assertThat(envelope.data().first()).isTrue();
        assertThat(envelope.data().last()).isFalse();
    }

    @Test
    void sensitiveDataMaskerRedactsNestedSecrets() {
        Map<String, Object> masked =
                SensitiveDataMasker.maskMap(
                        Map.of(
                                "email",
                                "user@example.com",
                                "password",
                                "MySecret1!",
                                "nested",
                                Map.of("refreshToken", "tok-123", "safe", "ok")));

        assertThat(masked.get("email")).isEqualTo("user@example.com");
        assertThat(masked.get("password")).isEqualTo("[REDACTED]");
        @SuppressWarnings("unchecked")
        Map<String, Object> nested = (Map<String, Object>) masked.get("nested");
        assertThat(nested.get("refreshToken")).isEqualTo("[REDACTED]");
        assertThat(nested.get("safe")).isEqualTo("ok");
    }

    @Test
    void validatorsCheckObjectIdAndPasswordPolicy() {
        ValidObjectIdValidator objectIdValidator = new ValidObjectIdValidator();
        assertThat(objectIdValidator.isValid("507f1f77bcf86cd799439011", null)).isTrue();
        assertThat(objectIdValidator.isValid("not-an-object-id", null)).isFalse();

        ValidPasswordValidator passwordValidator = new ValidPasswordValidator();
        assertThat(passwordValidator.isValid("StrongPass1!", null)).isTrue();
        assertThat(passwordValidator.isValid("weak", null)).isFalse();
    }

    @Test
    void productionConfigValidatorFailsClosedOnMissingSecurityInvariants() {
        MockEnvironment env = new MockEnvironment().withProperty("spring.profiles.active", "prod");
        env.setActiveProfiles("prod");

        AppProperties app = new AppProperties();
        SecurityProperties sec = new SecurityProperties();
        FeatureFlagsProperties flags = new FeatureFlagsProperties();

        ProductionConfigValidator validator = new ProductionConfigValidator(env, app, sec, flags);
        assertThatThrownBy(validator::validateProductionSettings)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT signing key/secret");
    }

    @Test
    void globalExceptionHandlerNormalizesAppExceptions() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        var response = handler.handleAppException(new ResourceNotFoundException("User", "123"));
        ApiErrorResponse body = response.getBody();

        assertThat(response.getStatusCode().value()).isEqualTo(404);
        assertThat(body).isNotNull();
        assertThat(body.success()).isFalse();
        assertThat(body.code()).isEqualTo("RESOURCE_NOT_FOUND");
    }
}
