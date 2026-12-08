package com.starter.core.common.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import org.slf4j.MDC;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
        boolean success, String message, T data, Instant timestamp, String correlationId) {

    public static <T> ApiResponse<T> ok(T data) {
        return ok(data, "Request completed successfully");
    }

    public static <T> ApiResponse<T> ok(T data, String message) {
        return new ApiResponse<>(true, message, data, Instant.now(), MDC.get("correlationId"));
    }

    public static ApiResponse<Void> message(String message) {
        return new ApiResponse<>(true, message, null, Instant.now(), MDC.get("correlationId"));
    }
}
