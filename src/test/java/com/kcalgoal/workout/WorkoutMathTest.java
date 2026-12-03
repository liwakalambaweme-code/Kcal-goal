package com.kcalgoal.workout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class WorkoutMathTest {

    private static final Instant T0 = Instant.parse("2026-12-01T08:00:00Z");

    private static void assertNumber(String expected, BigDecimal actual) {
        assertTrue(new BigDecimal(expected).compareTo(actual) == 0, "expected " + expected + " but was " + actual);
    }

    @Test
    void volumeIsWeightTimesReps() {
        assertNumber("640", WorkoutMath.volume(new BigDecimal("80"), 8));
        assertNumber("0", WorkoutMath.volume(BigDecimal.ZERO, 12));
        // 17.5 kg x 7 = 122.5
        assertNumber("122.5", WorkoutMath.volume(new BigDecimal("17.5"), 7));
    }

    @Test
    void estimatedOneRepMaxUsesEpley() {
        // 100 kg x 5 -> 100 * (1 + 5/30) = 116.666... -> 116.7
        assertNumber("116.7", WorkoutMath.estimatedOneRepMax(new BigDecimal("100"), 5));
        // a single rep is the weight itself
        assertNumber("140", WorkoutMath.estimatedOneRepMax(new BigDecimal("140"), 1));
        // 60 kg x 10 -> 80
        assertNumber("80", WorkoutMath.estimatedOneRepMax(new BigDecimal("60"), 10));
    }

    @Test
    void timerSubtractsPausedTime() {
        // 10 minutes since the start, 2 minutes of it paused
        assertEquals(480, WorkoutMath.elapsedSeconds(T0, null, 120, T0.plusSeconds(600)));
        // nothing paused
        assertEquals(600, WorkoutMath.elapsedSeconds(T0, null, 0, T0.plusSeconds(600)));
    }

    @Test
    void timerStandsStillWhilePaused() {
        Instant pausedAt = T0.plusSeconds(300);
        // paused after 5 minutes: whether we look 1 minute or 1 hour later, it still says 300
        assertEquals(300, WorkoutMath.elapsedSeconds(T0, pausedAt, 0, pausedAt.plusSeconds(60)));
        assertEquals(300, WorkoutMath.elapsedSeconds(T0, pausedAt, 0, pausedAt.plusSeconds(3600)));
        // earlier pauses still count
        assertEquals(240, WorkoutMath.elapsedSeconds(T0, pausedAt, 60, pausedAt.plusSeconds(3600)));
    }

    @Test
    void timerNeverGoesBelowZero() {
        assertEquals(0, WorkoutMath.elapsedSeconds(T0, null, 500, T0.plusSeconds(100)));
    }

    @Test
    void pauseAndResumeMoveTheClock() {
        Workout w = Workout.live(java.util.UUID.randomUUID(), "Leg day", java.time.LocalDate.of(2026, 12, 1), T0);
        w.pause(T0.plusSeconds(300));
        assertEquals(WorkoutStatus.PAUSED, w.getStatus());
        w.resume(T0.plusSeconds(420));
        assertEquals(WorkoutStatus.ACTIVE, w.getStatus());
        assertEquals(120, w.getPausedSeconds());
        w.finish(T0.plusSeconds(900));
        assertEquals(WorkoutStatus.COMPLETED, w.getStatus());
        // 900 seconds since the start minus 120 paused
        assertEquals(780, w.getDurationSeconds());
    }
}
