package com.kcalgoal.workout;

import com.kcalgoal.common.ApiException;
import com.kcalgoal.exercise.Exercise;
import com.kcalgoal.exercise.ExerciseService;
import com.kcalgoal.goal.MuscleGroup;
import com.kcalgoal.profile.UserClock;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WorkoutService {

    private static final LocalDate EARLIEST = LocalDate.of(2020, 1, 1);
    private static final int MAX_SETS_PER_LINE = 20;
    private static final int MAX_SETS_PER_WORKOUT = 200;
    private static final int MAX_MINUTES = 720;
    private static final int ASK_ABOVE_MINUTES = 300;

    private final WorkoutRepository workouts;
    private final WorkoutSetRepository sets;
    private final ExerciseService exercises;
    private final UserClock clock;

    public WorkoutService(WorkoutRepository workouts, WorkoutSetRepository sets, ExerciseService exercises,
                          UserClock clock) {
        this.workouts = workouts;
        this.sets = sets;
        this.exercises = exercises;
        this.clock = clock;
    }

    // ---------- manual workouts ----------

    @Transactional
    public WorkoutDtos.WorkoutView manual(UUID userId, WorkoutDtos.ManualWorkoutRequest r) {
        boolean confirm = Boolean.TRUE.equals(r.confirmUnusual());
        ZoneId zone = clock.zone(userId);
        Instant now = Instant.now();
        LocalDate today = LocalDate.now(zone);
        LocalDate day = r.date() == null ? today : r.date();
        if (day.isAfter(today)) {
            throw ApiException.invalidField("date", "The date cannot be in the future.");
        }
        if (day.isBefore(EARLIEST)) {
            throw ApiException.invalidField("date", "That date is too far in the past.");
        }
        Integer durationSeconds = null;
        if (r.durationMinutes() != null) {
            int minutes = r.durationMinutes();
            if (minutes < 1 || minutes > MAX_MINUTES) {
                throw ApiException.invalidField("durationMinutes", "Choose a duration between 1 and 720 minutes.");
            }
            if (!confirm && minutes > ASK_ABOVE_MINUTES) {
                throw ApiException.confirmationRequired("durationMinutes", minutes + " minutes is a long workout. Are you sure?");
            }
            durationSeconds = minutes * 60;
        }
        int total = 0;
        for (WorkoutDtos.SetInput line : r.exercises()) {
            total += lineSets(line);
        }
        if (total > MAX_SETS_PER_WORKOUT) {
            throw ApiException.invalidField("exercises", "A workout can have at most " + MAX_SETS_PER_WORKOUT + " sets.");
        }
        Instant startedAt = day.atTime(12, 0).atZone(zone).toInstant();
        if (startedAt.isAfter(now)) {
            startedAt = now;
        }
        String title = clean(r.title());
        Workout w = workouts.save(Workout.manual(userId, title, clean(r.notes()), day, startedAt, durationSeconds));

        List<WorkoutSet> saved = new ArrayList<>();
        Map<UUID, Integer> perExercise = new HashMap<>();
        int seq = 0;
        for (WorkoutDtos.SetInput line : r.exercises()) {
            Exercise ex = exercises.get(userId, line.exerciseId());
            BigDecimal weight = SetRules.weight(line.weightKg(), confirm);
            int reps = SetRules.reps(line.reps(), confirm);
            for (int i = 0; i < lineSets(line); i++) {
                int number = perExercise.merge(ex.getId(), 1, Integer::sum);
                saved.add(sets.save(new WorkoutSet(w.getId(), userId, ex.getId(), ex.getName(), ex.getMuscleGroup(),
                        ++seq, number, weight, reps, day)));
            }
        }
        return view(w, saved, now);
    }

    private static int lineSets(WorkoutDtos.SetInput line) {
        int n = line.sets() == null ? 1 : line.sets();
        if (n < 1 || n > MAX_SETS_PER_LINE) {
            throw ApiException.invalidField("sets", "Choose between 1 and 20 sets for each exercise.");
        }
        return n;
    }

    // ---------- live workouts ----------

    @Transactional
    public WorkoutDtos.WorkoutView start(UUID userId, String title) {
        if (!workouts.byStatuses(userId, EnumSet.of(WorkoutStatus.ACTIVE, WorkoutStatus.PAUSED), PageRequest.of(0, 1)).isEmpty()) {
            throw ApiException.conflict("WORKOUT_ALREADY_ACTIVE",
                    "You already have a workout in progress. Finish it or discard it first.");
        }
        Instant now = Instant.now();
        Workout w = workouts.save(Workout.live(userId, clean(title), clock.today(userId), now));
        return view(w, List.of(), now);
    }

    @Transactional(readOnly = true)
    public WorkoutDtos.WorkoutView active(UUID userId) {
        List<Workout> open = workouts.byStatuses(userId, EnumSet.of(WorkoutStatus.ACTIVE, WorkoutStatus.PAUSED),
                PageRequest.of(0, 1));
        if (open.isEmpty()) {
            throw ApiException.notFound("NO_ACTIVE_WORKOUT", "You have no workout in progress.");
        }
        Workout w = open.get(0);
        return view(w, sets.forWorkout(w.getId()), Instant.now());
    }

    @Transactional
    public WorkoutDtos.WorkoutView pause(UUID userId, UUID workoutId) {
        Workout w = owned(userId, workoutId);
        if (w.getStatus() != WorkoutStatus.ACTIVE) {
            throw ApiException.conflict("INVALID_STATE", "Only a running workout can be paused.");
        }
        Instant now = Instant.now();
        w.pause(now);
        return view(workouts.save(w), sets.forWorkout(w.getId()), now);
    }

    @Transactional
    public WorkoutDtos.WorkoutView resume(UUID userId, UUID workoutId) {
        Workout w = owned(userId, workoutId);
        if (w.getStatus() != WorkoutStatus.PAUSED) {
            throw ApiException.conflict("INVALID_STATE", "Only a paused workout can be resumed.");
        }
        Instant now = Instant.now();
        w.resume(now);
        return view(workouts.save(w), sets.forWorkout(w.getId()), now);
    }

    @Transactional
    public WorkoutDtos.WorkoutView finish(UUID userId, UUID workoutId) {
        Workout w = owned(userId, workoutId);
        if (!w.isOpen()) {
            throw ApiException.conflict("INVALID_STATE", "This workout is already finished.");
        }
        List<WorkoutSet> inWorkout = sets.forWorkout(w.getId());
        if (inWorkout.isEmpty()) {
            throw ApiException.conflict("EMPTY_WORKOUT",
                    "Add at least one set before finishing, or discard the workout.");
        }
        Instant now = Instant.now();
        w.finish(now);
        return view(workouts.save(w), inWorkout, now);
    }

    @Transactional
    public WorkoutDtos.AddSetResponse addSet(UUID userId, UUID workoutId, WorkoutDtos.AddSetRequest r) {
        Workout w = owned(userId, workoutId);
        if (w.getStatus() == WorkoutStatus.PAUSED) {
            throw ApiException.conflict("WORKOUT_PAUSED", "Resume the workout before adding sets.");
        }
        if (w.getStatus() == WorkoutStatus.COMPLETED) {
            throw ApiException.conflict("WORKOUT_FINISHED", "This workout is finished. Start a new one.");
        }
        boolean confirm = Boolean.TRUE.equals(r.confirmUnusual());
        Exercise ex = exercises.get(userId, r.exerciseId());
        BigDecimal weight = SetRules.weight(r.weightKg(), confirm);
        int reps = SetRules.reps(r.reps(), confirm);

        BigDecimal previousBest = sets.maxWeight(userId, ex.getId());
        List<WorkoutSet> existing = sets.forWorkout(w.getId());
        int seq = existing.size() + 1;
        int number = (int) existing.stream().filter(s -> s.getExerciseId().equals(ex.getId())).count() + 1;
        WorkoutSet saved = sets.save(new WorkoutSet(w.getId(), userId, ex.getId(), ex.getName(), ex.getMuscleGroup(),
                seq, number, weight, reps, w.getWorkoutDate()));
        boolean record = previousBest != null && weight.compareTo(previousBest) > 0;
        return new WorkoutDtos.AddSetResponse(setView(saved), record, previousBest);
    }

    @Transactional
    public void deleteSet(UUID userId, UUID workoutId, UUID setId) {
        owned(userId, workoutId);
        WorkoutSet s = sets.findOwned(setId, workoutId, userId)
                .orElseThrow(() -> ApiException.notFound("SET_NOT_FOUND", "That set was not found."));
        sets.delete(s);
    }

    // ---------- reading ----------

    @Transactional(readOnly = true)
    public WorkoutDtos.WorkoutView get(UUID userId, UUID workoutId) {
        Workout w = owned(userId, workoutId);
        return view(w, sets.forWorkout(w.getId()), Instant.now());
    }

    /** Finished workouts, newest first. */
    @Transactional(readOnly = true)
    public List<WorkoutDtos.WorkoutListItem> history(UUID userId, Integer limit) {
        int n = limit == null ? 20 : Math.max(1, Math.min(limit, 100));
        List<Workout> list = workouts.byStatuses(userId, EnumSet.of(WorkoutStatus.COMPLETED), PageRequest.of(0, n));
        if (list.isEmpty()) {
            return List.of();
        }
        Map<UUID, List<WorkoutSet>> byWorkout = sets.forWorkouts(list.stream().map(Workout::getId).toList()).stream()
                .collect(Collectors.groupingBy(WorkoutSet::getWorkoutId));
        List<WorkoutDtos.WorkoutListItem> out = new ArrayList<>();
        for (Workout w : list) {
            List<WorkoutSet> ws = byWorkout.getOrDefault(w.getId(), List.of());
            Set<MuscleGroup> groups = EnumSet.noneOf(MuscleGroup.class);
            ws.forEach(s -> groups.add(s.getMuscleGroup()));
            out.add(new WorkoutDtos.WorkoutListItem(w.getId().toString(), w.getTitle(), w.getWorkoutDate(),
                    w.getDurationSeconds(), ws.size(), totalVolume(ws), List.copyOf(groups)));
        }
        return out;
    }

    @Transactional
    public void delete(UUID userId, UUID workoutId) {
        workouts.delete(owned(userId, workoutId));
    }

    // ---------- helpers ----------

    private Workout owned(UUID userId, UUID workoutId) {
        return workouts.findOwned(workoutId, userId)
                .orElseThrow(() -> ApiException.notFound("WORKOUT_NOT_FOUND", "That workout was not found."));
    }

    private static String clean(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static BigDecimal totalVolume(List<WorkoutSet> ws) {
        BigDecimal sum = BigDecimal.ZERO;
        for (WorkoutSet s : ws) {
            sum = sum.add(WorkoutMath.volume(s.getWeightKg(), s.getReps()));
        }
        return sum;
    }

    static WorkoutDtos.SetView setView(WorkoutSet s) {
        return new WorkoutDtos.SetView(s.getId().toString(), s.getSeq(), s.getExerciseId().toString(),
                s.getExerciseName(), s.getMuscleGroup(), s.getSetNumber(), s.getWeightKg(), s.getReps(),
                WorkoutMath.volume(s.getWeightKg(), s.getReps()),
                WorkoutMath.estimatedOneRepMax(s.getWeightKg(), s.getReps()));
    }

    static WorkoutDtos.WorkoutView view(Workout w, List<WorkoutSet> ws, Instant now) {
        long elapsed = w.getStatus() == WorkoutStatus.COMPLETED
                ? (w.getDurationSeconds() == null ? 0 : w.getDurationSeconds())
                : WorkoutMath.elapsedSeconds(w.getStartedAt(), w.getPausedAt(), w.getPausedSeconds(), now);
        Map<UUID, List<WorkoutSet>> byExercise = new LinkedHashMap<>();
        for (WorkoutSet s : ws) {
            byExercise.computeIfAbsent(s.getExerciseId(), k -> new ArrayList<>()).add(s);
        }
        List<WorkoutDtos.ExerciseSummary> summaries = new ArrayList<>();
        for (List<WorkoutSet> group : byExercise.values()) {
            WorkoutSet first = group.get(0);
            BigDecimal top = group.stream().map(WorkoutSet::getWeightKg).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
            summaries.add(new WorkoutDtos.ExerciseSummary(first.getExerciseId().toString(), first.getExerciseName(),
                    first.getMuscleGroup(), group.size(), group.stream().mapToInt(WorkoutSet::getReps).sum(), top,
                    totalVolume(group)));
        }
        return new WorkoutDtos.WorkoutView(w.getId().toString(), w.getTitle(), w.getStatus(), w.getWorkoutDate(),
                w.getStartedAt(), w.getEndedAt(), elapsed, w.getNotes(), ws.size(), totalVolume(ws), summaries,
                ws.stream().map(WorkoutService::setView).toList());
    }
}
