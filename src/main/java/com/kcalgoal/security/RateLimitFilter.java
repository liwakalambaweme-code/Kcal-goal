package com.kcalgoal.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Slows down guessing on the login, registration and recovery addresses (/api/v1/auth/**):
 * too many requests from one IP address within a minute get 429 Too Many Requests.
 */
public class RateLimitFilter extends OncePerRequestFilter {

    private static final String PROTECTED_PREFIX = "/api/v1/auth/";

    private final FixedWindowLimiter limiter;

    public RateLimitFilter(FixedWindowLimiter limiter) {
        this.limiter = limiter;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(PROTECTED_PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        FixedWindowLimiter.Decision decision = limiter.hit(request.getRemoteAddr());
        if (decision.allowed()) {
            chain.doFilter(request, response);
            return;
        }
        JsonErrors.write(response, 429, "TOO_MANY_REQUESTS",
                "Too many attempts. Please wait a moment and try again.", decision.retryAfterSeconds());
    }
}
