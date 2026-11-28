package com.kcalgoal.common;

import java.util.List;
import org.springframework.http.HttpStatus;

/** A business-rule failure that should become a clean JSON error response. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;
    private final List<ApiError.FieldIssue> fieldErrors;
    private final Integer retryAfterSeconds;
    private final Integer attemptsRemaining;

    private ApiException(HttpStatus status, String code, String message,
                         List<ApiError.FieldIssue> fieldErrors,
                         Integer retryAfterSeconds, Integer attemptsRemaining) {
        super(message);
        this.status = status;
        this.code = code;
        this.fieldErrors = fieldErrors;
        this.retryAfterSeconds = retryAfterSeconds;
        this.attemptsRemaining = attemptsRemaining;
    }

    public static ApiException fieldError(HttpStatus status, String code, String field, String message) {
        return new ApiException(status, code, message,
                List.of(new ApiError.FieldIssue(field, message)), null, null);
    }

    public static ApiException badRequest(String code, String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, code, message, null, null, null);
    }

    public static ApiException unauthorized(String code, String message) {
        return new ApiException(HttpStatus.UNAUTHORIZED, code, message, null, null, null);
    }

    public static ApiException wrongCode(String message, int attemptsRemaining) {
        return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_CODE", message, null, null, attemptsRemaining);
    }

    public static ApiException tooManyRequests(String code, String message, int retryAfterSeconds) {
        return new ApiException(HttpStatus.TOO_MANY_REQUESTS, code, message, null, retryAfterSeconds, null);
    }

    public HttpStatus getStatus() { return status; }
    public String getCode() { return code; }
    public List<ApiError.FieldIssue> getFieldErrors() { return fieldErrors; }
    public Integer getRetryAfterSeconds() { return retryAfterSeconds; }
    public Integer getAttemptsRemaining() { return attemptsRemaining; }
}