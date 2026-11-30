package com.kcalgoal.common;

import java.util.LinkedHashSet;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ApiError> handleApi(ApiException e) {
        ApiError body = new ApiError(e.getStatus().value(), e.getCode(), e.getMessage(),
                e.getFieldErrors(), e.getRetryAfterSeconds(), e.getAttemptsRemaining());
        ResponseEntity.BodyBuilder response = ResponseEntity.status(e.getStatus());
        if (e.getRetryAfterSeconds() != null) {
            response.header("Retry-After", String.valueOf(e.getRetryAfterSeconds()));
        }
        return response.body(body);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException e) {
        // LinkedHashSet removes duplicate field+message pairs while keeping order.
        var issues = new LinkedHashSet<ApiError.FieldIssue>();
        e.getBindingResult().getFieldErrors().forEach(fe ->
                issues.add(new ApiError.FieldIssue(fe.getField(), fe.getDefaultMessage())));
        ApiError body = new ApiError(400, "VALIDATION_FAILED", "Some details need fixing.",
                List.copyOf(issues), null, null);
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiError> handleUnreadable(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(
                new ApiError(400, "MALFORMED_REQUEST", "The request could not be read.", null, null, null));
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class, MissingRequestHeaderException.class})
    ResponseEntity<ApiError> handleBadParameter(Exception e) {
        return ResponseEntity.badRequest().body(
                new ApiError(400, "INVALID_PARAMETER", "A request parameter is missing or not valid.", null, null, null));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ApiError> handleNoResource(NoResourceFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                new ApiError(404, "NOT_FOUND", "That address does not exist.", null, null, null));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ApiError> handleMethod(HttpRequestMethodNotSupportedException e) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(
                new ApiError(405, "METHOD_NOT_ALLOWED", "That action is not allowed here.", null, null, null));
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    ResponseEntity<ApiError> handleMediaType(HttpMediaTypeNotSupportedException e) {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).body(
                new ApiError(415, "UNSUPPORTED_MEDIA_TYPE", "Send JSON please.", null, null, null));
    }

    /** Safety net: two people grabbing the same unique value at the same instant hit a unique index. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiError> handleIntegrity(DataIntegrityViolationException e) {
        log.warn("Data integrity violation", e);
        return ResponseEntity.status(HttpStatus.CONFLICT).body(
                new ApiError(409, "CONFLICT", "That was just taken or changed. Please try again.",
                        null, null, null));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> handleOther(Exception e) {
        log.error("Unhandled error", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                new ApiError(500, "INTERNAL_ERROR", "Something went wrong on our side.", null, null, null));
    }
}