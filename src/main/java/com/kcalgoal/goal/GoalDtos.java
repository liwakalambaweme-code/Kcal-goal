package com.kcalgoal.goal;

import com.kcalgoal.weight.WeightDtos;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class GoalDtos {

    private GoalDtos() {}

    /** weightObjective and/or buildMuscle must be given. Choosing muscle groups turns buildMuscle on. */
    public record GoalRequest(
            WeightObjective weightObjective,
            Boolean buildMuscle,
            List<MuscleGroup> muscleFocus,
            @Valid WeightDtos.WeightInput targetWeight,
            BigDecimal weeklyRateKg) {}

    public record GoalView(String id, WeightObjective weightObjective, boolean buildMuscle, List<MuscleGroup> muscleFocus,
                           BigDecimal startWeightKg, BigDecimal targetWeightKg, BigDecimal weeklyRateKg,
                           GoalStatus status, Instant startedAt, Instant endedAt) {
        static GoalView of(Goal g) {
            return new GoalView(g.getId().toString(), g.getWeightObjective(), g.isBuildMuscle(),
                    g.getMuscleFocus().stream().sorted().toList(), g.getStartWeightKg(), g.getTargetWeightKg(),
                    g.getWeeklyRateKg(), g.getStatus(), g.getStartedAt(), g.getEndedAt());
        }
    }

    public record CurrentGoalResponse(boolean hasGoal, GoalView goal) {}
}