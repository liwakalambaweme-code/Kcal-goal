package com.kcalgoal.workout;

import com.kcalgoal.common.ApiException;
import com.kcalgoal.exercise.Exercise;
import com.kcalgoal.exercise.ExerciseService;
import com.kcalgoal.goal.MuscleGroup;
import com.kcalgoal.profile.UserClock;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Progress over time for one exercise, and training totals for a period. */
@Service
public class ProgressService {

    private static final int HISTORY_LIMIT = 1000;

    private final WorkoutSetRepository sets;
    private final WorkoutRepository workouts;
    private final ExerciseService exercises;
    private final UserClock clock;

    public ProgressService(WorkoutSetRepository sets, WorkoutRepository workouts, ExerciseService exercises,
                           UserClock clock) {
        this.sets = sets;
        this.workouts = workouts;
        this.exercises = exercises;
        this.clock = clock;
    }

    /** One point per training day (oldest first), plus all-time bests. */
    @Transactional(readOnly = true)
    public WorkoutDtos.ProgressResponse exercise(UUID userId, UUID exerciseId) {
        Exercise ex = exercises.get(userId, exerciseId);
        List<WorkoutSet> history = new ArrayList<>(sets.history(userId, exerciseId, PageRequest.of(0, HISTORY_LIMIT)));
        Collections.reverse(history);

        Map<LocalDate, List<WorkoutSet>> byDay = new TreeMap<>();
        for (WorkoutSet s : history) {
            byDay.computeIfAbsent(s.getPerformedOn(), k -> new ArrayList<>()).add(s);
        }
        List<WorkoutDtos.SessionPoint> points = new ArrayList<>();
        BigDecimal bestWeight = null;
        BigDecimal bestOneRm = null;
        for (Map.Entry<LocalDate, List<WorkoutSet>> day : byDay.entrySet()) {
            BigDecimal top = BigDecimal.ZERO;
            BigDecimal volume = BigDecimal.ZERO;
            BigDecimal oneRm = BigDecimal.ZERO;
            int reps = 0;
            for (WorkoutSet s : day.getValue()) {
                top = top.max(s.getWeightKg());
                volume = volume.add(WorkoutMath.volume(s.getWeightKg(), s.getReps()));
                oneRm = oneRm.max(WorkoutMath.estimatedOneRepMax(s.getWeightKg(), s.getReps()));
                reps += s.getReps();
            }
            points.add(new WorkoutDtos.SessionPoint(day.getKey(), day.getValue().size(), reps, top, volume, oneRm));
            bestWeight = bestWeight == null ? top : bestWeight.max(top);
            bestOneRm = bestOneRm == null ? oneRm : bestOneRm.max(oneRm);
        }
        BigDecimal change = points.size() < 2 ? null
                : points.get(points.size() - 1).topWeightKg().subtract(points.get(0).topWeightKg());
        return new WorkoutDtos.ProgressResponse(ex.getId().toString(), ex.getName(), bestWeight, bestOneRm, points, change);
    }

    /** Totals for the last N days (7 to 365, default 30). */
    @Transactional(readOnly = true)
    public WorkoutDtos.StatsResponse stats(UUID userId, Integer days) {
        int n = days == null ? 30 : days;
        if (n < 7 || n > 365) {
            throw ApiException.invalidField("days", "Choose between 7 and 365 days.");
        }
        LocalDate from = clock.today(userId).minusDays(n - 1L);
        List<WorkoutSet> recent = sets.since(userId, from);
        long finished = workouts.countSince(userId, WorkoutStatus.COMPLETED, from);

        Map<MuscleGroup, int[]> counts = new EnumMap<>(MuscleGroup.class);
        Map<MuscleGroup, BigDecimal> volumes = new EnumMap<>(MuscleGroup.class);
        BigDecimal total = BigDecimal.ZERO;
        for (WorkoutSet s : recent) {
            BigDecimal v = WorkoutMath.volume(s.getWeightKg(), s.getReps());
            total = total.add(v);
            counts.computeIfAbsent(s.getMuscleGroup(), k -> new int[1])[0]++;
            volumes.merge(s.getMuscleGroup(), v, BigDecimal::add);
        }
        List<WorkoutDtos.GroupStat> groups = new ArrayList<>();
        counts.forEach((g, c) -> groups.add(new WorkoutDtos.GroupStat(g, c[0], volumes.get(g))));
        BigDecimal perWeek = BigDecimal.valueOf(finished * 7L).divide(BigDecimal.valueOf(n), 1, RoundingMode.HALF_UP);
        return new WorkoutDtos.StatsResponse(n, finished, recent.size(), total, perWeek, groups);
    }
}
