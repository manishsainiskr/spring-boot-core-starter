package com.starter.core.common.exception;

import org.springframework.http.HttpStatus;

public class StorageException extends BaseAppException {
    public StorageException(String message) {
        super(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.STORAGE_ERROR, message);
    }

    public StorageException(String message, Throwable cause) {
        super(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.STORAGE_ERROR, message, cause);
    }
}
