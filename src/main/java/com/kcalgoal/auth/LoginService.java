package com.kcalgoal.auth;

import com.kcalgoal.account.AccountStatusRules;
import com.kcalgoal.auth.LoginDtos.LoginRequest;
import com.kcalgoal.auth.LoginDtos.LoginResponse;
import com.kcalgoal.common.ApiException;
import com.kcalgoal.session.SessionService;
import com.kcalgoal.user.User;
import com.kcalgoal.user.UserRepository;
import com.kcalgoal.user.UserStatus;
import com.kcalgoal.verification.EmailSender;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LoginService {

    private static final String BAD_DETAILS = "Incorrect details";

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final SessionService sessions;
    private final EmailSender emailSender;
    private final LoginProperties props;
    /** Checked when the account does not exist, so "no such user" takes as long as "wrong password". */
    private final String dummyHash;

    public LoginService(UserRepository users, PasswordEncoder encoder, SessionService sessions,
                        EmailSender emailSender, LoginProperties props) {
        this.users = users;
        this.encoder = encoder;
        this.sessions = sessions;
        this.emailSender = emailSender;
        this.props = props;
        this.dummyHash = encoder.encode("not-a-real-password-1");
    }

    /** noRollbackFor: failed attempts must be saved even though an error is thrown. */
    @Transactional(noRollbackFor = ApiException.class)
    public LoginResponse login(LoginRequest req) {
        String identifier = req.identifier().trim();
        Optional<User> found = identifier.contains("@")
                ? users.findByEmail(identifier.toLowerCase(Locale.ROOT))
                : users.findByUsername(identifier);

        Instant now = Instant.now();
        if (found.isEmpty()) {
            encoder.matches(req.password(), dummyHash);
            throw invalidCredentials();
        }
        User user = found.get();
        // A closed account can still log in during its 30-day waiting time (that brings it back).
        // Anything else that is not active (for example an under-age account) is refused.
        if (user.getStatus() != UserStatus.ACTIVE && !AccountStatusRules.canRestore(user, now)) {
            encoder.matches(req.password(), dummyHash);
            throw invalidCredentials();
        }

        if (user.isLocked(now)) {
            // The password is not even checked while locked.
            throw locked(now, user);
        }

        if (!encoder.matches(req.password(), user.getPasswordHash())) {
            boolean lockedNow = user.registerFailedLogin(
                    now, props.maxFailedAttempts(), props.lockoutBase(), props.lockoutCap());
            if (lockedNow) {
                emailSender.sendLockoutNotice(user.getEmail(), user.getUsername(),
                        Duration.between(now, user.getLockedUntil()));
                throw locked(now, user);
            }
            throw invalidCredentials();
        }

        user.clearLoginFailures();
        if (user.getStatus() != UserStatus.ACTIVE) {
            AccountStatusRules.restore(user);
        }
        String token = sessions.create(user);
        return new LoginResponse(token, user.getId(), user.getUsername(), user.getEmail(), user.isEmailVerified());
    }

    private static ApiException invalidCredentials() {
        // Same text for "no such account" and "wrong password" so nobody can probe for accounts.
        return ApiException.unauthorized("INVALID_CREDENTIALS", BAD_DETAILS);
    }

    private static ApiException locked(Instant now, User user) {
        long seconds = Duration.between(now, user.getLockedUntil()).toSeconds() + 1;
        return ApiException.tooManyRequests("ACCOUNT_LOCKED",
                "Too many wrong passwords. Please try again later.", (int) seconds);
    }
}
