package com.kcalgoal.auth;

import com.kcalgoal.auth.AuthDtos.*;
import com.kcalgoal.user.UserRepository;
import com.kcalgoal.verification.VerificationService;
import jakarta.validation.Valid;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final RegistrationService registration;
    private final VerificationService verification;
    private final UserRepository users;

    public AuthController(RegistrationService registration, VerificationService verification, UserRepository users) {
        this.registration = registration;
        this.verification = verification;
        this.users = users;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterResponse register(@Valid @RequestBody RegisterRequest request) {
        return registration.register(request);
    }

    @PostMapping("/verify-email")
    public VerifyEmailResponse verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
        verification.verify(request.email().trim().toLowerCase(Locale.ROOT), request.code());
        return new VerifyEmailResponse(true);
    }

    /** Always answers 202 with the same text, whether or not the email exists, so it cannot be used to find accounts. */
    @PostMapping("/resend-verification")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public MessageResponse resend(@Valid @RequestBody ResendVerificationRequest request) {
        users.findByEmail(request.email().trim().toLowerCase(Locale.ROOT))
                .filter(u -> !u.isEmailVerified())
                .ifPresent(verification::issueCode);
        return new MessageResponse("If that email needs verifying, a new code is on its way.");
    }
}