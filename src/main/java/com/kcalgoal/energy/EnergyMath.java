package com.kcalgoal.energy;

/** Energy estimates. Walking and workouts are counted ABOVE resting, so nothing is counted twice. */
public final class EnergyMath {

    /** Resistance training is about 5 METs; 1 MET is the resting rate, so the extra is 4 METs. */
    static final double WORKOUT_EXTRA_MET = 4.0;

    private EnergyMath() {}

    /** Calories spent in a workout above resting: extra METs x body weight (kg) x hours. */
    public static double workoutNetKcal(double weightKg, long durationSeconds) {
        return WORKOUT_EXTRA_MET * weightKg * (durationSeconds / 3600.0);
    }
}
