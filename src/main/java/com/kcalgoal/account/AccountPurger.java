package com.kcalgoal.account;

import com.kcalgoal.user.User;
import com.kcalgoal.user.UserStatus;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Permanently removes accounts that are past their waiting time:
 * - accounts whose owner asked for deletion more than 30 days ago (and under-age accounts, which are closed
 *   with a deletion date far in the past, so they go on the next run);
 * - accounts whose email was never verified, after a number of days.
 * Everything that belongs to the person is removed: the database deletes their rows with the account, and the
 * custom foods and exercises (which have no foreign key on purpose) are deleted here.
 */
@Component
public class AccountPurger {

    private static final Logger log = LoggerFactory.getLogger(AccountPurger.class);

    /** How long a deleted account can still be brought back by logging in. */
    public static final Duration GRACE = Duration.ofDays(30);

    public record Result(int requestedDeletions, int unverifiedAccounts) {}

    private final AccountCleanupRepository cleanup;
    private final JdbcTemplate jdbc;
    private final int unverifiedDays;

    public AccountPurger(AccountCleanupRepository cleanup, JdbcTemplate jdbc,
                         @Value("${kcalgoal.housekeeping.unverified-days:14}") int unverifiedDays) {
        this.cleanup = cleanup;
        this.jdbc = jdbc;
        this.unverifiedDays = unverifiedDays;
    }

    @Transactional
    public Result runOnce(Instant now) {
        int requested = 0;
        for (User u : cleanup.pendingDeletionBefore(UserStatus.PENDING_DELETION, now.minus(GRACE))) {
            erase(u.getId());
            requested++;
        }
        int unverified = 0;
        for (User u : cleanup.unverifiedCreatedBefore(UserStatus.ACTIVE, now.minus(Duration.ofDays(unverifiedDays)))) {
            erase(u.getId());
            unverified++;
        }
        if (requested + unverified > 0) {
            log.info("Housekeeping removed {} deleted and {} unverified accounts", requested, unverified);
        }
        return new Result(requested, unverified);
    }

    private void erase(UUID userId) {
        jdbc.update("DELETE FROM foods WHERE owner_user_id = ?", userId);
        jdbc.update("DELETE FROM exercises WHERE owner_user_id = ?", userId);
        // sessions, diary, workouts, devices, sleep, identities... all go with the account (ON DELETE CASCADE)
        jdbc.update("DELETE FROM users WHERE id = ?", userId);
    }
}
