package com.starter.core.common.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;
import org.slf4j.MDC;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiErrorResponse(
        boolean success,
        int status,
        String code,
        String message,
        String correlationId,
        List<FieldErrorItem> fieldErrors,
        Instant timestamp) {

    public static ApiErrorResponse of(
            int status, String code, String message, List<FieldErrorItem> fieldErrors) {
        return new ApiErrorResponse(
                false,
                status,
                code,
                message,
                MDC.get("correlationId"),
                fieldErrors == null || fieldErrors.isEmpty() ? null : fieldErrors,
                Instant.now());
    }
}
