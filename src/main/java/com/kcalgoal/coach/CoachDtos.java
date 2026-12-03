package com.kcalgoal.coach;

import com.kcalgoal.goal.MuscleGroup;
import com.kcalgoal.workout.WorkoutDtos;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class CoachDtos {

    private CoachDtos() {}

    /** The suggestion fields are null when the person has no history for the exercise yet. */
    public record SuggestionResponse(String exerciseId, String exerciseName, LocalDate lastSessionDate,
                                     BigDecimal lastTopWeightKg, BigDecimal suggestedWeightKg,
                                     Integer suggestedReps, String message) {}

    public record BalanceResponse(int days, List<WorkoutDtos.GroupStat> trained, List<MuscleGroup> notTrained,
                                  String message) {}
}
