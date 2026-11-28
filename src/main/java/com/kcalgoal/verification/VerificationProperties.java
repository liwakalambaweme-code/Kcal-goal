package com.kcalgoal.verification;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("kcalgoal.verification")
public record VerificationProperties(
        @DefaultValue("10m") @NotNull Duration codeTtl,
        @DefaultValue("5") @Min(1) int maxAttempts,
        @DefaultValue("60s") @NotNull Duration resendCooldown,
        @DefaultValue("5") @Min(1) int maxCodesPerHour,
        @NotBlank @Size(min = 32, message = "must be at least 32 characters") String hmacSecret) {
}