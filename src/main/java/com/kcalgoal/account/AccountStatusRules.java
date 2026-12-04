package com.kcalgoal.account;

import com.kcalgoal.user.User;
import com.kcalgoal.user.UserStatus;
import java.time.Instant;

/** Who may come back after asking to delete their account. */
public final class AccountStatusRules {

    private AccountStatusRules() {}

    /**
     * A closed account can be brought back only inside the 30-day waiting time. Under-age accounts are closed
     * with a deletion date far in the past, so they never qualify.
     */
    public static boolean canRestore(User user, Instant now) {
        return user.getStatus() == UserStatus.PENDING_DELETION
                && user.getDeletionRequestedAt() != null
                && user.getDeletionRequestedAt().isAfter(now.minus(AccountPurger.GRACE));
    }

    public static void restore(User user) {
        user.setStatus(UserStatus.ACTIVE);
        user.setDeletionRequestedAt(null);
    }
}
