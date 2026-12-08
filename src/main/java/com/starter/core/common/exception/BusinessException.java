package com.starter.core.common.exception;

import org.springframework.http.HttpStatus;

public class BusinessException extends BaseAppException {
    public BusinessException(String message) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, ErrorCode.BUSINESS_ERROR, message);
    }

    public BusinessException(ErrorCode code, String message) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, code, message);
    }
}
