package com.kcalgoal.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class RecoveryDtos {

    private RecoveryDtos() {}

    private static final String LETTER_AND_DIGIT = "^(?=.*\\p{L})(?=.*\\p{Nd}).*$";

    /** identifier = username or email */
    public record LoginCodeRequest(
            @NotBlank(message = "Enter your username or email") String identifier) {}

    public record LoginCodeVerifyRequest(
            @NotBlank(message = "Enter your username or email") String identifier,
            @NotBlank(message = "Enter the 6-digit code")
            @Pattern(regexp = "^\\d{6}$", message = "The code is 6 digits") String code) {}

    public record PasswordResetRequest(
            @NotBlank(message = "Enter your email")
            @Pattern(regexp = AuthDtos.EMAIL_REGEX, message = "Enter a valid email address") String email) {}

    public record PasswordResetConfirmRequest(
            @NotBlank(message = "Enter your email")
            @Pattern(regexp = AuthDtos.EMAIL_REGEX, message = "Enter a valid email address") String email,

            @NotBlank(message = "Enter the 6-digit code")
            @Pattern(regexp = "^\\d{6}$", message = "The code is 6 digits") String code,

            @NotBlank(message = "Choose a password")
            @Size(min = 8, max = 64, message = "Password must be 8 to 64 characters")
            @Pattern(regexp = LETTER_AND_DIGIT, message = "Password needs at least one letter and one number")
            String newPassword,

            @NotBlank(message = "Confirm your password") String newPasswordConfirm) {}

    public record ChangePasswordRequest(
            @NotBlank(message = "Enter your current password") String currentPassword,

            @NotBlank(message = "Choose a password")
            @Size(min = 8, max = 64, message = "Password must be 8 to 64 characters")
            @Pattern(regexp = LETTER_AND_DIGIT, message = "Password needs at least one letter and one number")
            String newPassword,

            @NotBlank(message = "Confirm your password") String newPasswordConfirm) {}
}
