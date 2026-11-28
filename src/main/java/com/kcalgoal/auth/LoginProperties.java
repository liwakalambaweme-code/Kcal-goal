package com.kcalgoal.auth;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("kcalgoal.login")
public record LoginProperties(
        @DefaultValue("5") @Min(1) int maxFailedAttempts,
        @DefaultValue("15m") @NotNull Duration lockoutBase,
        @DefaultValue("24h") @NotNull Duration lockoutCap) {
}