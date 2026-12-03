package com.kcalgoal.workout;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;

/** The sums behind workouts. Pure functions so they can be tested without a database. */
public final class WorkoutMath {

    private WorkoutMath() {}

    /** Weight times repetitions, in kg. Bodyweight sets (0 kg) count as 0. */
    public static BigDecimal volume(BigDecimal weightKg, int reps) {
        return weightKg.multiply(BigDecimal.valueOf(reps)).setScale(1, RoundingMode.HALF_UP);
    }

    /**
     * Estimated one-repetition maximum with the Epley formula: weight x (1 + reps / 30).
     * One rep is the weight itself. It is an estimate, and gets less reliable above about 10 reps.
     */
    public static BigDecimal estimatedOneRepMax(BigDecimal weightKg, int reps) {
        if (reps <= 1) {
            return weightKg.setScale(1, RoundingMode.HALF_UP);
        }
        BigDecimal factor = BigDecimal.ONE.add(BigDecimal.valueOf(reps).divide(BigDecimal.valueOf(30), 6, RoundingMode.HALF_UP));
        return weightKg.multiply(factor).setScale(1, RoundingMode.HALF_UP);
    }

    /**
     * Seconds actually spent training: start to end, minus time spent paused. While paused, the clock
     * stands still at the moment the pause began.
     */
    public static long elapsedSeconds(Instant startedAt, Instant pausedAt, long pausedSeconds, Instant now) {
        Instant effectiveEnd = pausedAt != null ? pausedAt : now;
        long total = Duration.between(startedAt, effectiveEnd).getSeconds() - pausedSeconds;
        return Math.max(0, total);
    }
}
