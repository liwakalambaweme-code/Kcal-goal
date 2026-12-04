package com.kcalgoal.device;

/** Estimates from a step count. They are estimates, not measurements. */
public final class WalkingMath {

    static final double DEFAULT_HEIGHT_CM = 170;
    static final double DEFAULT_WEIGHT_KG = 70;

    private WalkingMath() {}

    /** Stride is about 41.5% of height. */
    public static double distanceKm(int steps, double heightCm) {
        double strideMetres = 0.415 * heightCm / 100.0;
        return steps * strideMetres / 1000.0;
    }

    /**
     * Calories spent walking ABOVE resting: about 0.5 kcal per kg of body weight per km. Resting energy is
     * counted separately, so using the net figure avoids counting the same energy twice.
     */
    public static double netKcal(double distanceKm, double weightKg) {
        return 0.5 * weightKg * distanceKm;
    }
}
