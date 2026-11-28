package com.kcalgoal.auth;

import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

public final class LoginDtos {

    private LoginDtos() {}

    /** identifier = username or email */
    public record LoginRequest(
            @NotBlank(message = "Enter your username or email") String identifier,
            @NotBlank(message = "Enter your password") String password) {}

    public record LoginResponse(String token, UUID userId, String username, String email, boolean emailVerified) {}

    public record MeResponse(UUID userId, String username, String email, boolean emailVerified) {}
}
