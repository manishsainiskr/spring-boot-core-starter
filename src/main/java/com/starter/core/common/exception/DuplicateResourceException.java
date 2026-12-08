package com.starter.core.common.exception;

import org.springframework.http.HttpStatus;

public class DuplicateResourceException extends BaseAppException {
    public DuplicateResourceException(String message) {
        super(HttpStatus.CONFLICT, ErrorCode.DUPLICATE_RESOURCE, message);
    }
}
