package com.kcalgoal.achievement;

import com.kcalgoal.goal.WeightObjective;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Which weight milestones (in kg changed in the goal's direction) a person has reached. */
public final class MilestonePlanner {

    private static final int[] FIXED = {1, 2, 5, 10, 15, 20, 25, 30, 35, 40, 45, 50, 60, 70, 80, 90, 100};

    private MilestonePlanner() {}

    public static List<BigDecimal> reached(BigDecimal changeKg) {
        List<BigDecimal> out = new ArrayList<>();
        for (int m : FIXED) {
            if (changeKg.compareTo(new BigDecimal(m)) >= 0) out.add(new BigDecimal(m));
        }
        return out;
    }

    /** Change in the goal's direction: kg lost for LOSE_WEIGHT, kg gained for GAIN_WEIGHT, else zero. */
    public static BigDecimal progress(WeightObjective objective, BigDecimal startKg, BigDecimal weightKg) {
        if (objective == WeightObjective.LOSE_WEIGHT) return startKg.subtract(weightKg);
        if (objective == WeightObjective.GAIN_WEIGHT) return weightKg.subtract(startKg);
        return BigDecimal.ZERO;
    }

    public static boolean goalReached(WeightObjective objective, BigDecimal targetKg, BigDecimal weightKg) {
        if (targetKg == null) return false;
        if (objective == WeightObjective.LOSE_WEIGHT) return weightKg.compareTo(targetKg) <= 0;
        if (objective == WeightObjective.GAIN_WEIGHT) return weightKg.compareTo(targetKg) >= 0;
        return false;
    }
}