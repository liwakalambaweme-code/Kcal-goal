package com.kcalgoal.workout;

import com.kcalgoal.goal.MuscleGroup;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class WorkoutDtos {

    private WorkoutDtos() {}

    // ---------- requests ----------

    /** One line of a manual workout: "5 sets of squats at 80 kg, 8 reps" = sets 5, weightKg 80, reps 8. */
    public record SetInput(
            @NotNull(message = "Choose an exercise.") UUID exerciseId,
            @NotNull(message = "Enter the weight in kg (0 for bodyweight).") BigDecimal weightKg,
            @NotNull(message = "Enter the number of repetitions.") Integer reps,
            Integer sets) {}

    public record ManualWorkoutRequest(
            LocalDate date,
            @Size(max = 80, message = "Keep the title under 80 characters.") String title,
            @Size(max = 500, message = "Keep the notes under 500 characters.") String notes,
            Integer durationMinutes,
            @NotEmpty(message = "Add at least one exercise.") @Size(max = 40, message = "That is too many exercises for one workout.")
            List<@Valid SetInput> exercises,
            Boolean confirmUnusual) {}

    public record StartWorkoutRequest(@Size(max = 80, message = "Keep the title under 80 characters.") String title) {}

    public record AddSetRequest(
            @NotNull(message = "Choose an exercise.") UUID exerciseId,
            @NotNull(message = "Enter the weight in kg (0 for bodyweight).") BigDecimal weightKg,
            @NotNull(message = "Enter the number of repetitions.") Integer reps,
            Boolean confirmUnusual) {}

    // ---------- responses ----------

    public record SetView(String id, int seq, String exerciseId, String exerciseName, MuscleGroup muscleGroup,
                          int setNumber, BigDecimal weightKg, int reps, BigDecimal volumeKg,
                          BigDecimal estimatedOneRepMaxKg) {}

    public record ExerciseSummary(String exerciseId, String exerciseName, MuscleGroup muscleGroup, int sets,
                                  int totalReps, BigDecimal topWeightKg, BigDecimal volumeKg) {}

    public record WorkoutView(String id, String title, WorkoutStatus status, LocalDate date, Instant startedAt,
                              Instant endedAt, long elapsedSeconds, String notes, int totalSets,
                              BigDecimal totalVolumeKg, List<ExerciseSummary> exercises, List<SetView> sets) {}

    public record WorkoutListItem(String id, String title, LocalDate date, Integer durationSeconds, int totalSets,
                                  BigDecimal totalVolumeKg, List<MuscleGroup> muscleGroups) {}

    /** newPersonalRecord is true when this set is heavier than anything logged before for the exercise. */
    public record AddSetResponse(SetView set, boolean newPersonalRecord, BigDecimal previousBestKg) {}

    public record GroupStat(MuscleGroup muscleGroup, int sets, BigDecimal volumeKg) {}

    public record StatsResponse(int days, long workouts, int sets, BigDecimal volumeKg, BigDecimal workoutsPerWeek,
                                List<GroupStat> byMuscleGroup) {}

    public record SessionPoint(LocalDate date, int sets, int totalReps, BigDecimal topWeightKg, BigDecimal volumeKg,
                               BigDecimal bestEstimatedOneRepMaxKg) {}

    public record ProgressResponse(String exerciseId, String exerciseName, BigDecimal bestWeightKg,
                                   BigDecimal bestEstimatedOneRepMaxKg, List<SessionPoint> sessions,
                                   BigDecimal topWeightChangeKg) {}
}
