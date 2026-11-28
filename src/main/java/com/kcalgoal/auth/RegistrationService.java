package com.kcalgoal.auth;

import com.kcalgoal.auth.AuthDtos.RegisterRequest;
import com.kcalgoal.auth.AuthDtos.RegisterResponse;
import com.kcalgoal.common.ApiException;
import com.kcalgoal.user.User;
import com.kcalgoal.user.UserRepository;
import com.kcalgoal.verification.VerificationService;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrationService {

    private static final String UNAVAILABLE = "This username isn't available";

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final BlockedUsernames blockedUsernames;
    private final VerificationService verification;
    private final TermsProperties terms;

    public RegistrationService(UserRepository users, PasswordEncoder passwordEncoder,
                               BlockedUsernames blockedUsernames, VerificationService verification,
                               TermsProperties terms) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.blockedUsernames = blockedUsernames;
        this.verification = verification;
        this.terms = terms;
    }

    @Transactional
    public RegisterResponse register(RegisterRequest req) {
        String username = req.username().trim();
        String email = req.email().trim().toLowerCase(Locale.ROOT);

        if (!req.password().equals(req.passwordConfirm())) {
            throw ApiException.fieldError(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED",
                    "passwordConfirm", "Passwords do not match");
        }
        if (req.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            // BCrypt only reads the first 72 bytes; refuse rather than silently ignore the rest.
            throw ApiException.fieldError(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED",
                    "password", "Password is too long");
        }
        if (!Boolean.TRUE.equals(req.termsAccepted())) {
            throw ApiException.fieldError(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED",
                    "termsAccepted", "You must accept the terms");
        }
        if (blockedUsernames.isBlocked(username)) {
            // Deliberately neutral: never say which word was rejected.
            throw ApiException.fieldError(HttpStatus.BAD_REQUEST, "USERNAME_UNAVAILABLE", "username", UNAVAILABLE);
        }

        Instant now = Instant.now();
        String hash = passwordEncoder.encode(req.password());
        Optional<User> existingByEmail = users.findByEmail(email);
        Optional<User> existingByUsername = users.findByUsername(username);

        User user;
        if (existingByEmail.isPresent()) {
            user = existingByEmail.get();
            if (user.isEmailVerified()) {
                throw ApiException.fieldError(HttpStatus.CONFLICT, "EMAIL_TAKEN", "email",
                        "This email is already registered");
            }
            if (existingByUsername.isPresent() && !existingByUsername.get().getId().equals(user.getId())) {
                throw usernameTaken();
            }
            // An earlier attempt with this email never finished: replace it with this one.
            user.setUsername(username);
            user.setPasswordHash(hash);
            user.setTermsVersion(terms.currentVersion());
            user.setTermsAcceptedAt(now);
        } else {
            if (existingByUsername.isPresent()) {
                throw usernameTaken();
            }
            user = users.saveAndFlush(new User(username, email, hash, terms.currentVersion(), now));
        }

        Instant expiresAt = verification.issueCode(user);
        return new RegisterResponse(user.getId(), user.getEmail(), expiresAt);
    }

    private static ApiException usernameTaken() {
        return ApiException.fieldError(HttpStatus.CONFLICT, "USERNAME_TAKEN", "username",
                "This username is already taken");
    }
}