package com.kcalgoal.security;

import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * Counts hits per key (for example an IP address) in fixed time windows: at most {@code limit} hits per window.
 * Held in memory, so it is per server instance (fine for one backend; use a shared store if you scale out).
 * A limit of 0 or less switches the limiter off.
 */
public final class FixedWindowLimiter {

    public record Decision(boolean allowed, int retryAfterSeconds) {}

    private record Window(long startMillis, int hits) {}

    private static final int CLEAN_UP_ABOVE = 10_000;

    private final int limit;
    private final long windowMillis;
    private final LongSupplier clock;
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

    public FixedWindowLimiter(int limit, long windowMillis, LongSupplier clock) {
        this.limit = limit;
        this.windowMillis = windowMillis;
        this.clock = clock;
    }

    public Decision hit(String key) {
        if (limit <= 0) {
            return new Decision(true, 0);
        }
        long now = clock.getAsLong();
        if (windows.size() > CLEAN_UP_ABOVE) {
            windows.entrySet().removeIf(e -> now - e.getValue().startMillis() >= windowMillis);
        }
        Window window = windows.compute(key, (k, old) ->
                old == null || now - old.startMillis() >= windowMillis
                        ? new Window(now, 1)
                        : new Window(old.startMillis(), old.hits() + 1));
        if (window.hits() <= limit) {
            return new Decision(true, 0);
        }
        long waitMillis = window.startMillis() + windowMillis - now;
        int seconds = (int) Math.max(1, (waitMillis + 999) / 1000);
        return new Decision(false, seconds);
    }
}
