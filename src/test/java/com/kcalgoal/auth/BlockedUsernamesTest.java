package com.kcalgoal.auth;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BlockedUsernamesTest {

    private final BlockedUsernames blocked = new BlockedUsernames("");

    @Test
    void blocksReservedWordsIgnoringCase() {
        assertTrue(blocked.isBlocked("Admin"));
        assertTrue(blocked.isBlocked("SUPPORT"));
    }

    @Test
    void blocksLookAlikeDigitsAndSeparators() {
        assertTrue(blocked.isBlocked("adm1n"));
        assertTrue(blocked.isBlocked("ad.min"));
        assertTrue(blocked.isBlocked("r00t"));
    }

    @Test
    void blocksWholeWordInsideLongerName() {
        assertTrue(blocked.isBlocked("admin_john"));
        assertTrue(blocked.isBlocked("admin123"));
    }

    @Test
    void doesNotBlockInnocentSubstrings() {
        assertFalse(blocked.isBlocked("administrate"));
        assertFalse(blocked.isBlocked("mbaweme"));
        assertFalse(blocked.isBlocked("helpful_hank"));
    }
}