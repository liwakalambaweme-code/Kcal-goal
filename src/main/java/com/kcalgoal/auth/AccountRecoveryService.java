package com.kcalgoal.auth;

import com.kcalgoal.auth.LoginDtos.LoginResponse;
import com.kcalgoal.auth.RecoveryDtos.ChangePasswordRequest;
import com.kcalgoal.auth.RecoveryDtos.PasswordResetConfirmRequest;
import com.kcalgoal.authcode.AuthCodePurpose;
import com.kcalgoal.authcode.AuthCodeService;
import com.kcalgoal.common.ApiException;
import com.kcalgoal.session.SessionService;
import com.kcalgoal.user.User;
import com.kcalgoal.user.UserRepository;
import com.kcalgoal.user.UserStatus;
import com.kcalgoal.verification.EmailSender;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Email-code login, forgot password, and change password. */
@Service
public class AccountRecoveryService {

    private final UserRepository users;
    private final AuthCodeService authCodes;
    private final PasswordEncoder encoder;
    private final SessionService sessions;
    private final EmailSender emailSender;

    public AccountRecoveryService(UserRepository users, AuthCodeService authCodes, PasswordEncoder encoder,
                                  SessionService sessions, EmailSender emailSender) {
        this.users = users;
        this.authCodes = authCodes;
        this.encoder = encoder;
        this.sessions = sessions;
        this.emailSender = emailSender;
    }

    // ---------- login by emailed code ----------

    /** Silent when the account does not exist or is unverified, so it cannot be used to find accounts. */
    @Transactional
    public void requestLoginCode(String identifier) {
        findByIdentifier(identifier).filter(this::canUseEmailCodes)
                .ifPresent(u -> authCodes.issue(u, AuthCodePurpose.LOGIN));
    }

    /** Works even while the password is locked out, and clears that lockout. */
    @Transactional(noRollbackFor = ApiException.class)
    public LoginResponse loginWithCode(String identifier, String code) {
        User user = findByIdentifier(identifier).filter(this::canUseEmailCodes)
                .orElseThrow(AuthCodeService::notActive);
        authCodes.consume(user, AuthCodePurpose.LOGIN, code);
        user.clearLoginFailures();
        String token = sessions.create(user);
        return new LoginResponse(token, user.getId(), user.getUsername(), user.getEmail(), user.isEmailVerified());
    }

    // ---------- forgot password ----------

    @Transactional
    public void requestPasswordReset(String email) {
        users.findByEmail(email.trim().toLowerCase(Locale.ROOT)).filter(this::canUseEmailCodes)
                .ifPresent(u -> authCodes.issue(u, AuthCodePurpose.PASSWORD_RESET));
    }

    @Transactional(noRollbackFor = ApiException.class)
    public void resetPassword(PasswordResetConfirmRequest req) {
        // Cheap checks first, so a typo in the new password does not burn a code attempt.
        checkNewPassword(req.newPassword(), req.newPasswordConfirm());

        User user = users.findByEmail(req.email().trim().toLowerCase(Locale.ROOT))
                .filter(this::canUseEmailCodes)
                .orElseThrow(AuthCodeService::notActive);
        authCodes.consume(user, AuthCodePurpose.PASSWORD_RESET, req.code());

        user.setPasswordHash(encoder.encode(req.newPassword()));
        user.clearLoginFailures();
        sessions.revokeAll(user.getId());
        emailSender.sendPasswordChangedNotice(user.getEmail(), user.getUsername());
    }

    // ---------- change password (logged in) ----------

    /** Keeps the session that made the request and ends all the others. */
    @Transactional(noRollbackFor = ApiException.class)
    public void changePassword(UUID userId, String rawToken, ChangePasswordRequest req) {
        checkNewPassword(req.newPassword(), req.newPasswordConfirm());

        User user = users.findById(userId).orElseThrow(
                () -> ApiException.unauthorized("UNAUTHORIZED", "Please log in again."));
        if (!encoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw ApiException.fieldError(HttpStatus.BAD_REQUEST, "WRONG_PASSWORD",
                    "currentPassword", "Current password is incorrect");
        }

        user.setPasswordHash(encoder.encode(req.newPassword()));
        sessions.revokeOthers(rawToken);
        emailSender.sendPasswordChangedNotice(user.getEmail(), user.getUsername());
    }

    // ---------- helpers ----------

    private Optional<User> findByIdentifier(String identifier) {
        String id = identifier.trim();
        return id.contains("@") ? users.findByEmail(id.toLowerCase(Locale.ROOT)) : users.findByUsername(id);
    }

    private boolean canUseEmailCodes(User user) {
        return user.isEmailVerified() && user.getStatus() == UserStatus.ACTIVE;
    }

    private static void checkNewPassword(String password, String confirm) {
        if (!password.equals(confirm)) {
            throw ApiException.fieldError(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED",
                    "newPasswordConfirm", "Passwords do not match");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            // BCrypt only reads the first 72 bytes; refuse rather than silently ignore the rest.
            throw ApiException.fieldError(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED",
                    "newPassword", "Password is too long");
        }
    }
}