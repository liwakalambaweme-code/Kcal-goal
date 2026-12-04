package com.kcalgoal.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.kcalgoal.user.User;
import com.kcalgoal.user.UserStatus;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class AccountStatusRulesTest {

    private static final Instant NOW = Instant.parse("2026-12-03T12:00:00Z");

    private static User user(UserStatus status, Instant deletionRequestedAt) {
        User u = new User("someone", "someone@example.com", "hash", "1.0", NOW);
        u.setStatus(status);
        u.setDeletionRequestedAt(deletionRequestedAt);
        return u;
    }

    @Test
    void aRecentlyClosedAccountCanComeBack() {
        assertTrue(AccountStatusRules.canRestore(user(UserStatus.PENDING_DELETION, NOW.minus(Duration.ofDays(3))), NOW));
        assertTrue(AccountStatusRules.canRestore(user(UserStatus.PENDING_DELETION, NOW.minus(Duration.ofDays(29))), NOW));
    }

    @Test
    void anAccountPastTheWaitingTimeCannot() {
        assertFalse(AccountStatusRules.canRestore(user(UserStatus.PENDING_DELETION, NOW.minus(Duration.ofDays(31))), NOW));
        // under-age accounts are closed with a date 60 days back
        assertFalse(AccountStatusRules.canRestore(user(UserStatus.PENDING_DELETION, NOW.minus(Duration.ofDays(60))), NOW));
    }

    @Test
    void activeAccountsAndMissingDatesDoNotQualify() {
        assertFalse(AccountStatusRules.canRestore(user(UserStatus.ACTIVE, null), NOW));
        assertFalse(AccountStatusRules.canRestore(user(UserStatus.PENDING_DELETION, null), NOW));
    }

    @Test
    void restoringReopensTheAccount() {
        User u = user(UserStatus.PENDING_DELETION, NOW.minus(Duration.ofDays(1)));
        AccountStatusRules.restore(u);
        assertEquals(UserStatus.ACTIVE, u.getStatus());
        assertNull(u.getDeletionRequestedAt());
    }
}
