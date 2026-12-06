package com.kcalgoal.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class FixedWindowLimiterTest {

    private final AtomicLong now = new AtomicLong(1_000_000);

    private FixedWindowLimiter limiter(int limit) {
        return new FixedWindowLimiter(limit, 60_000, now::get);
    }

    @Test
    void allowsUpToTheLimitThenBlocks() {
        var limiter = limiter(3);
        assertTrue(limiter.hit("a").allowed());
        assertTrue(limiter.hit("a").allowed());
        assertTrue(limiter.hit("a").allowed());
        assertFalse(limiter.hit("a").allowed());
    }

    @Test
    void tellsHowLongToWait() {
        var limiter = limiter(1);
        limiter.hit("a");
        now.addAndGet(20_000);
        var blocked = limiter.hit("a");
        assertFalse(blocked.allowed());
        assertEquals(40, blocked.retryAfterSeconds());
    }

    @Test
    void waitIsAlwaysAtLeastOneSecond() {
        var limiter = limiter(1);
        limiter.hit("a");
        now.addAndGet(59_999);
        assertTrue(limiter.hit("a").retryAfterSeconds() >= 1);
    }

    @Test
    void aNewWindowStartsFresh() {
        var limiter = limiter(1);
        limiter.hit("a");
        assertFalse(limiter.hit("a").allowed());
        now.addAndGet(60_000);
        assertTrue(limiter.hit("a").allowed());
    }

    @Test
    void differentKeysAreCountedSeparately() {
        var limiter = limiter(1);
        assertTrue(limiter.hit("a").allowed());
        assertFalse(limiter.hit("a").allowed());
        assertTrue(limiter.hit("b").allowed());
    }

    @Test
    void zeroLimitSwitchesItOff() {
        var limiter = limiter(0);
        for (int i = 0; i < 100; i++) {
            assertTrue(limiter.hit("a").allowed());
        }
    }
}
