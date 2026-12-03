package com.kcalgoal.coach;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import com.kcalgoal.goal.MuscleGroup;

/**
 * Simple, cautious coaching rules (progressive overload). The coach suggests small steps and never
 * claims that a food or exercise will grow a specific muscle.
 */
public final class CoachRules {

    static final int TOP_OF_RANGE = 12;
    static final BigDecimal STEP_KG = new BigDecimal("2.5");

    private CoachRules() {}

    public record Suggestion(BigDecimal weightKg, int reps, String message) {}

    /**
     * @param topWeightKg heaviest weight used last session
     * @param repsAtTop   repetitions of every set done at that weight (not empty)
     */
    public static Suggestion next(BigDecimal topWeightKg, List<Integer> repsAtTop) {
        int min = repsAtTop.stream().mapToInt(Integer::intValue).min().orElse(1);
        String w = topWeightKg.stripTrailingZeros().toPlainString();
        if (topWeightKg.signum() == 0) {
            int target = min + 1;
            return new Suggestion(topWeightKg, target,
                    "Bodyweight last time. Aim for " + target + " reps on every set.");
        }
        if (min >= TOP_OF_RANGE) {
            BigDecimal up = topWeightKg.add(STEP_KG);
            return new Suggestion(up, 8, "You did " + TOP_OF_RANGE + " or more reps on every set at " + w
                    + " kg. Next time try " + up.stripTrailingZeros().toPlainString() + " kg and aim for 8 reps.");
        }
        int target = Math.min(TOP_OF_RANGE, min + 1);
        return new Suggestion(topWeightKg, target,
                "Stay at " + w + " kg and aim for " + target + " reps on every set.");
    }

    /** Muscle groups with no sets in the period. */
    public static List<MuscleGroup> untrained(Set<MuscleGroup> trained) {
        return java.util.Arrays.stream(MuscleGroup.values()).filter(g -> !trained.contains(g)).toList();
    }

    public static String balanceMessage(int trainedCount, List<MuscleGroup> untrained, int days) {
        if (trainedCount == 0) {
            return "No workouts logged in the last " + days + " days. Pick any muscle group to get started.";
        }
        if (untrained.isEmpty()) {
            return "You trained every muscle group in the last " + days + " days. Nicely balanced.";
        }
        return "Not trained in the last " + days + " days: "
                + String.join(", ", untrained.stream().map(g -> g.name().toLowerCase()).toList())
                + ". Consider adding one of them to your next workout.";
    }
}
