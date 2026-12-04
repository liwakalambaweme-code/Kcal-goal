package com.kcalgoal.account;

import com.kcalgoal.common.ApiException;
import com.kcalgoal.session.SessionService;
import com.kcalgoal.social.AuthIdentityRepository;
import com.kcalgoal.user.User;
import com.kcalgoal.user.UserRepository;
import com.kcalgoal.user.UserStatus;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Two-phase deletion. Phase 1 (this class): the account is closed and every session ends, but nothing is erased.
 * Logging in again within 30 days brings it back. Phase 2 (AccountPurger): after 30 days everything is erased.
 */
@Service
public class AccountService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final SessionService sessions;
    private final AuthIdentityRepository identities;

    public AccountService(UserRepository users, PasswordEncoder encoder, SessionService sessions,
                          AuthIdentityRepository identities) {
        this.users = users;
        this.encoder = encoder;
        this.sessions = sessions;
        this.identities = identities;
    }

    @Transactional
    public AccountDtos.DeletionResponse requestDeletion(UUID userId, String password) {
        User user = users.findById(userId)
                .orElseThrow(() -> ApiException.unauthorized("UNAUTHORIZED", "Please log in again."));
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw ApiException.conflict("ALREADY_REQUESTED", "Deletion was already requested for this account.");
        }
        boolean socialOnly = (password == null || password.isBlank()) && identities.existsByUserId(userId);
        if (!socialOnly && (password == null || !encoder.matches(password, user.getPasswordHash()))) {
            throw ApiException.fieldError(HttpStatus.BAD_REQUEST, "WRONG_PASSWORD", "password", "Password is incorrect");
        }
        Instant now = Instant.now();
        user.setStatus(UserStatus.PENDING_DELETION);
        user.setDeletionRequestedAt(now);
        users.save(user);
        sessions.revokeAll(userId);
        return new AccountDtos.DeletionResponse(now, now.plus(AccountPurger.GRACE),
                "Your account is closed and will be permanently deleted after 30 days. "
                        + "Log in again before then to keep it.");
    }
}
