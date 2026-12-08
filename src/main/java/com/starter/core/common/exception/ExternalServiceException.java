package com.starter.core.common.exception;

import org.springframework.http.HttpStatus;

public class ExternalServiceException extends BaseAppException {
    public ExternalServiceException(String message) {
        super(HttpStatus.BAD_GATEWAY, ErrorCode.EXTERNAL_SERVICE_ERROR, message);
    }

    public ExternalServiceException(String message, Throwable cause) {
        super(HttpStatus.BAD_GATEWAY, ErrorCode.EXTERNAL_SERVICE_ERROR, message, cause);
    }
}
