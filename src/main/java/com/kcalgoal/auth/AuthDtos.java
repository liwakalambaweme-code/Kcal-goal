package com.kcalgoal.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

/** Request and response shapes for the auth endpoints. */
public final class AuthDtos {

    private AuthDtos() {}

    public static final String EMAIL_REGEX =
            "^[A-Za-z0-9._%+'-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$";

    public record RegisterRequest(
            @NotBlank(message = "Choose a username")
            @Size(min = 3, max = 30, message = "Username must be 3 to 30 characters")
            @Pattern(regexp = "^[^@\\s\\p{Cntrl}]*$", message = "Username cannot contain @ or spaces")
            String username,

            @NotBlank(message = "Enter your email")
            @Size(max = 254, message = "Email is too long")
            @Pattern(regexp = EMAIL_REGEX, message = "Enter a valid email address")
            String email,

            @NotBlank(message = "Choose a password")
            @Size(min = 8, max = 64, message = "Password must be 8 to 64 characters")
            @Pattern(regexp = "^(?=.*\\p{L})(?=.*\\p{Nd}).*$",
                    message = "Password needs at least one letter and one number")
            String password,

            @NotBlank(message = "Confirm your password")
            String passwordConfirm,

            @NotNull(message = "You must accept the terms")
            Boolean termsAccepted) {}

    public record RegisterResponse(UUID userId, String email, Instant codeExpiresAt) {}

    public record VerifyEmailRequest(
            @NotBlank(message = "Enter your email")
            @Pattern(regexp = EMAIL_REGEX, message = "Enter a valid email address")
            String email,

            @NotBlank(message = "Enter the 6-digit code")
            @Pattern(regexp = "^\\d{6}$", message = "The code is 6 digits")
            String code) {}

    public record VerifyEmailResponse(boolean verified) {}

    public record ResendVerificationRequest(
            @NotBlank(message = "Enter your email")
            @Pattern(regexp = EMAIL_REGEX, message = "Enter a valid email address")
            String email) {}

    public record MessageResponse(String message) {}
}