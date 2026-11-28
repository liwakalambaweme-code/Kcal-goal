package com.kcalgoal.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

/** The one JSON shape every error response uses, so the app can always parse it. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(
        int status,
        String code,
        String message,
        List<FieldIssue> fieldErrors,
        Integer retryAfterSeconds,
        Integer attemptsRemaining) {

    public record FieldIssue(String field, String message) {}
}