package com.starter.core.common.response;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.starter.core.common.exception.ErrorCode;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

/** Shared JSON error writer for servlet filters and security handlers outside MVC advice. */
public final class FilterErrorResponseWriter {

    private FilterErrorResponseWriter() {}

    public static void write(
            HttpServletResponse response,
            ObjectMapper objectMapper,
            HttpStatus status,
            ErrorCode code,
            String message)
            throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        ApiErrorResponse payload = ApiErrorResponse.of(status.value(), code.name(), message, null);
        objectMapper.writeValue(response.getOutputStream(), payload);
    }
}
