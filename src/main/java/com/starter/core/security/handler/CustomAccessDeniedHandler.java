package com.starter.core.security.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.starter.core.common.exception.ErrorCode;
import com.starter.core.common.response.ApiErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CustomAccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException)
            throws IOException {
        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        ApiErrorResponse payload =
                ApiErrorResponse.of(
                        HttpStatus.FORBIDDEN.value(),
                        ErrorCode.FORBIDDEN.name(),
                        "You do not have permission to perform this action.",
                        null);
        objectMapper.writeValue(response.getOutputStream(), payload);
    }
}
