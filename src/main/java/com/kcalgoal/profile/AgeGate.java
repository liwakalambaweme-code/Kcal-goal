package com.kcalgoal.profile;

import com.kcalgoal.session.SessionService;
import com.kcalgoal.user.UserRepository;
import com.kcalgoal.user.UserStatus;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Closes the account of someone who says they are under 13. It runs in its own transaction so the
 * closure is kept even though the profile request itself is rejected (and rolled back).
 * The deletion date is set far in the past so the cleanup job removes the data on its next run.
 */
@Component
public class AgeGate {

    private final UserRepository users;
    private final SessionService sessions;

    public AgeGate(UserRepository users, SessionService sessions) {
        this.users = users;
        this.sessions = sessions;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void blockUnderAge(UUID userId) {
        users.findById(userId).ifPresent(u -> {
            u.setStatus(UserStatus.PENDING_DELETION);
            u.setDeletionRequestedAt(Instant.now().minus(60, ChronoUnit.DAYS));
            users.save(u);
        });
        sessions.revokeAll(userId);
    }
}