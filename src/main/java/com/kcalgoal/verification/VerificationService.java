package com.kcalgoal.verification;

import com.kcalgoal.common.ApiException;
import com.kcalgoal.user.User;
import com.kcalgoal.user.UserRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VerificationService {

    private final EmailVerificationRepository codes;
    private final UserRepository users;
    private final CodeHasher hasher;
    private final EmailSender emailSender;
    private final VerificationProperties props;

    public VerificationService(EmailVerificationRepository codes, UserRepository users,
                               CodeHasher hasher, EmailSender emailSender, VerificationProperties props) {
        this.codes = codes;
        this.users = users;
        this.hasher = hasher;
        this.emailSender = emailSender;
        this.props = props;
    }

    /**
     * Nullifies older codes, creates a new one, emails it. Enforces the resend cooldown
     * and the hourly cap. Returns when the new code expires.
     */
    @Transactional
    public Instant issueCode(User user) {
        Instant now = Instant.now();

        Optional<EmailVerification> newest = codes.findFirstByUser_IdOrderByCreatedAtDesc(user.getId());
        if (newest.isPresent()) {
            Instant allowedAt = newest.get().getCreatedAt().plus(props.resendCooldown());
            if (allowedAt.isAfter(now)) {
                throw ApiException.tooManyRequests("RESEND_COOLDOWN",
                        "Please wait before requesting another code.",
                        secondsUntil(now, allowedAt));
            }
        }
        Instant hourAgo = now.minus(Duration.ofHours(1));
        if (codes.countByUser_IdAndCreatedAtAfter(user.getId(), hourAgo) >= props.maxCodesPerHour()) {
            throw ApiException.tooManyRequests("RESEND_LIMIT",
                    "Too many codes requested. Please try again later.", 3600);
        }

        codes.invalidateAllUsable(user.getId(), now);

        String code = hasher.newCode();
        Instant expiresAt = now.plus(props.codeTtl());
        codes.save(new EmailVerification(user, user.getEmail(), hasher.hash(user.getId(), code), expiresAt));
        emailSender.sendVerificationCode(user.getEmail(), user.getUsername(), code, props.codeTtl());
        return expiresAt;
    }

    /**
     * Checks a submitted code. Wrong guesses are saved even though an error is thrown
     * (noRollbackFor), otherwise the attempt counter would never move.
     */
    @Transactional(noRollbackFor = ApiException.class)
    public void verify(String email, String submittedCode) {
        User user = users.findByEmail(email).orElseThrow(VerificationService::invalidCode);
        if (user.isEmailVerified()) {
            return; // already done: verifying twice is harmless
        }

        EmailVerification v = codes
                .findFirstByUser_IdAndConsumedAtIsNullAndInvalidatedAtIsNullOrderByCreatedAtDesc(user.getId())
                .orElseThrow(() -> ApiException.badRequest("CODE_NOT_ACTIVE",
                        "That code is no longer active. Please request a new one."));

        Instant now = Instant.now();
        if (v.isExpired(now)) {
            throw ApiException.badRequest("CODE_EXPIRED", "That code has expired. Please request a new one.");
        }

        if (!hasher.matches(user.getId(), submittedCode, v.getCodeHash())) {
            v.recordFailedAttempt();
            int remaining = props.maxAttempts() - v.getFailedAttempts();
            if (remaining <= 0) {
                v.invalidate();
                throw ApiException.badRequest("CODE_NOT_ACTIVE",
                        "Too many wrong attempts. Please request a new code.");
            }
            throw ApiException.wrongCode("That code is incorrect.", remaining);
        }

        v.consume();
        user.setEmailVerifiedAt(now);
    }

    private static ApiException invalidCode() {
        // Same answer for "no such email" as for a wrong code, so this cannot be used to find accounts.
        return ApiException.badRequest("CODE_NOT_ACTIVE", "That code is no longer active. Please request a new one.");
    }

    private static int secondsUntil(Instant now, Instant later) {
        return (int) Math.max(1, Duration.between(now, later).toSeconds() + 1);
    }
}