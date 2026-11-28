package com.kcalgoal.session;

import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("kcalgoal.session")
public record SessionProperties(@DefaultValue("30d") @NotNull Duration inactivityTimeout) {
}