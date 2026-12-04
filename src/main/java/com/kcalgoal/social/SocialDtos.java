package com.kcalgoal.social;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public final class SocialDtos {

    private SocialDtos() {}

    /** termsAccepted is needed only the first time (when a new account is created). */
    public record SocialLoginRequest(
            @NotNull(message = "Choose GOOGLE or APPLE.") Provider provider,
            @NotBlank(message = "The sign-in token is missing.") String idToken,
            Boolean termsAccepted) {}
}
