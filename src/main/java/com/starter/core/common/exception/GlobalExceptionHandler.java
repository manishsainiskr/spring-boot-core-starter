package com.starter.core.common.exception;

import com.starter.core.common.response.ApiErrorResponse;
import com.starter.core.common.response.FieldErrorItem;
import jakarta.validation.ConstraintViolationException;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BaseAppException.class)
    public ResponseEntity<ApiErrorResponse> handleAppException(BaseAppException ex) {
        HttpHeaders headers = new HttpHeaders();
        if (ex instanceof RateLimitExceededException rateEx) {
            headers.add("Retry-After", String.valueOf(rateEx.getRetryAfterSeconds()));
        }
        return ResponseEntity.status(ex.getStatus())
                .headers(headers)
                .body(
                        ApiErrorResponse.of(
                                ex.getStatus().value(),
                                ex.getErrorCode().name(),
                                ex.getMessage(),
                                null));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        List<FieldErrorItem> fieldErrors =
                ex.getBindingResult().getFieldErrors().stream()
                        .map(
                                err ->
                                        new FieldErrorItem(
                                                err.getField(),
                                                err.getDefaultMessage(),
                                                err.getCode()))
                        .toList();
        return ResponseEntity.badRequest()
                .body(
                        ApiErrorResponse.of(
                                HttpStatus.BAD_REQUEST.value(),
                                ErrorCode.VALIDATION_ERROR.name(),
                                "Validation failed. Please review the highlighted fields.",
                                fieldErrors));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleConstraintViolation(
            ConstraintViolationException ex) {
        List<FieldErrorItem> fieldErrors =
                ex.getConstraintViolations().stream()
                        .map(
                                v ->
                                        new FieldErrorItem(
                                                v.getPropertyPath().toString(),
                                                v.getMessage(),
                                                "CONSTRAINT_VIOLATION"))
                        .toList();
        return ResponseEntity.badRequest()
                .body(
                        ApiErrorResponse.of(
                                HttpStatus.BAD_REQUEST.value(),
                                ErrorCode.VALIDATION_ERROR.name(),
                                "Validation failed.",
                                fieldErrors));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidJson(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest()
                .body(
                        ApiErrorResponse.of(
                                HttpStatus.BAD_REQUEST.value(),
                                ErrorCode.INVALID_JSON.name(),
                                "Malformed JSON request body.",
                                null));
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiErrorResponse> handleUnsupportedMedia(
            HttpMediaTypeNotSupportedException ex) {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .body(
                        ApiErrorResponse.of(
                                HttpStatus.UNSUPPORTED_MEDIA_TYPE.value(),
                                ErrorCode.UNSUPPORTED_MEDIA_TYPE.name(),
                                "Unsupported media type.",
                                null));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex) {
        return ResponseEntity.badRequest()
                .body(
                        ApiErrorResponse.of(
                                HttpStatus.BAD_REQUEST.value(),
                                ErrorCode.BAD_REQUEST.name(),
                                "Invalid parameter value for '" + ex.getName() + "'.",
                                null));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiErrorResponse> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.badRequest()
                .body(
                        ApiErrorResponse.of(
                                HttpStatus.BAD_REQUEST.value(),
                                ErrorCode.BAD_REQUEST.name(),
                                ex.getMessage(),
                                null));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiErrorResponse> handleAuthentication(AuthenticationException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(
                        ApiErrorResponse.of(
                                HttpStatus.UNAUTHORIZED.value(),
                                ErrorCode.UNAUTHORIZED.name(),
                                "Authentication failed or session expired.",
                                null));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(
                        ApiErrorResponse.of(
                                HttpStatus.FORBIDDEN.value(),
                                ErrorCode.FORBIDDEN.name(),
                                "You do not have permission to perform this action.",
                                null));
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicateKey(DuplicateKeyException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(
                        ApiErrorResponse.of(
                                HttpStatus.CONFLICT.value(),
                                ErrorCode.DUPLICATE_RESOURCE.name(),
                                "A resource with the same unique identifier already exists.",
                                null));
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ApiErrorResponse> handleOptimisticLock(
            OptimisticLockingFailureException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(
                        ApiErrorResponse.of(
                                HttpStatus.CONFLICT.value(),
                                ErrorCode.OPTIMISTIC_LOCK_CONFLICT.name(),
                                "The resource was modified concurrently. Please refresh and retry.",
                                null));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiErrorResponse> handleMaxUpload(MaxUploadSizeExceededException ex) {
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(
                        ApiErrorResponse.of(
                                HttpStatus.PAYLOAD_TOO_LARGE.value(),
                                ErrorCode.FILE_TOO_LARGE.name(),
                                "Uploaded file exceeds the maximum allowed size.",
                                null));
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ApiErrorResponse> handleDataAccess(DataAccessException ex) {
        log.error("Database access error occurred", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(
                        ApiErrorResponse.of(
                                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                                ErrorCode.INTERNAL_SERVER_ERROR.name(),
                                "A database error occurred while processing the request.",
                                null));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleGeneric(Exception ex) {
        log.error("Unhandled server error", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(
                        ApiErrorResponse.of(
                                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                                ErrorCode.INTERNAL_SERVER_ERROR.name(),
                                "An unexpected error occurred.",
                                null));
    }
}
