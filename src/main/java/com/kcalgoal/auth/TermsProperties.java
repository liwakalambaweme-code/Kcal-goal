package com.kcalgoal.auth;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("kcalgoal.terms")
public record TermsProperties(@DefaultValue("1.0") @NotBlank String currentVersion) {
}
