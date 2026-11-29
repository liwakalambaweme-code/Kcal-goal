package com.kcalgoal.authcode;

import com.kcalgoal.common.ApiException;
import com.kcalgoal.user.User;
import com.kcalgoal.verification.CodeHasher;
import com.kcalgoal.verification.EmailSender;
import com.kcalgoal.verification.VerificationProperties;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Issues and checks the emailed codes for LOGIN and PASSWORD_RESET. Same rules as the
 * email-verification codes (10 minutes, 5 wrong tries, single use, newest only) and the
 * same settings. The purpose is mixed into the hash, so a login code can never reset a password.
 */
@Service
public class AuthCodeService {

    private final AuthCodeRepository codes;
    private final CodeHasher hasher;
    private final EmailSender emailSender;
    private final VerificationProperties props;

    public AuthCodeService(AuthCodeRepository codes, CodeHasher hasher,
                           EmailSender emailSender, VerificationProperties props) {
        this.codes = codes;
        this.hasher = hasher;
        this.emailSender = emailSender;
        this.props = props;
    }

    /**
     * Sends a fresh code. Returns false (and sends nothing) when the cooldown or hourly cap
     * applies. It never throws for that, so callers cannot be used to find out which accounts exist.
     */
    @Transactional
    public boolean issue(User user, AuthCodePurpose purpose) {
        Instant now = Instant.now();

        Optional<AuthCode> newest = codes.findFirstByUser_IdAndPurposeOrderByCreatedAtDesc(user.getId(), purpose);
        if (newest.isPresent() && newest.get().getCreatedAt().plus(props.resendCooldown()).isAfter(now)) {
            return false;
        }
        Instant hourAgo = now.minus(Duration.ofHours(1));
        if (codes.countByUser_IdAndPurposeAndCreatedAtAfter(user.getId(), purpose, hourAgo)
                >= props.maxCodesPerHour()) {
            return false;
        }

        codes.invalidateAllUsable(user.getId(), purpose, now);

        String code = hasher.newCode();
        codes.save(new AuthCode(user, purpose, hashFor(user, purpose, code), now.plus(props.codeTtl())));
        switch (purpose) {
            case LOGIN -> emailSender.sendLoginCode(user.getEmail(), user.getUsername(), code, props.codeTtl());
            case PASSWORD_RESET -> emailSender.sendPasswordResetCode(
                    user.getEmail(), user.getUsername(), code, props.codeTtl());
        }
        return true;
    }

    /**
     * Checks a submitted code and uses it up. Throws if it is wrong, expired or dead. Wrong guesses
     * are saved (noRollbackFor); callers must also use noRollbackFor on their own @Transactional.
     */
    @Transactional(noRollbackFor = ApiException.class)
    public void consume(User user, AuthCodePurpose purpose, String submittedCode) {
        AuthCode c = codes
                .findFirstByUser_IdAndPurposeAndConsumedAtIsNullAndInvalidatedAtIsNullOrderByCreatedAtDesc(
                        user.getId(), purpose)
                .orElseThrow(AuthCodeService::notActive);

        if (c.isExpired(Instant.now())) {
            throw ApiException.badRequest("CODE_EXPIRED", "That code has expired. Please request a new one.");
        }

        if (!hasher.matches(user.getId(), purpose + ":" + submittedCode, c.getCodeHash())) {
            c.recordFailedAttempt();
            int remaining = props.maxAttempts() - c.getFailedAttempts();
            if (remaining <= 0) {
                c.invalidate();
                throw ApiException.badRequest("CODE_NOT_ACTIVE",
                        "Too many wrong attempts. Please request a new code.");
            }
            throw ApiException.wrongCode("That code is incorrect.", remaining);
        }
        c.consume();
    }

    /** Same answer for "no such account" as for "no usable code". */
    public static ApiException notActive() {
        return ApiException.badRequest("CODE_NOT_ACTIVE", "That code is no longer active. Please request a new one.");
    }

    private String hashFor(User user, AuthCodePurpose purpose, String code) {
        return hasher.hash(user.getId(), purpose + ":" + code);
    }
}