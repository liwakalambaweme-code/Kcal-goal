package com.kcalgoal.security;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Writes the same JSON error shape as the controllers (ApiError), for the places where a filter
 * answers before any controller runs.
 */
final class JsonErrors {

    private JsonErrors() {}

    static void write(HttpServletResponse response, int status, String code, String message,
                      Integer retryAfterSeconds) throws IOException {
        StringBuilder json = new StringBuilder()
                .append("{\"status\":").append(status)
                .append(",\"code\":\"").append(escape(code)).append('"')
                .append(",\"message\":\"").append(escape(message)).append('"');
        if (retryAfterSeconds != null) {
            json.append(",\"retryAfterSeconds\":").append(retryAfterSeconds);
            response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
        }
        json.append('}');
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(json.toString());
    }

    private static String escape(String text) {
        return text.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
