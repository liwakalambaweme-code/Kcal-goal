package com.kcalgoal.coach;

import com.kcalgoal.common.ApiException;
import com.kcalgoal.exercise.Exercise;
import com.kcalgoal.exercise.ExerciseService;
import com.kcalgoal.goal.MuscleGroup;
import com.kcalgoal.profile.UserClock;
import com.kcalgoal.workout.WorkoutDtos;
import com.kcalgoal.workout.WorkoutMath;
import com.kcalgoal.workout.WorkoutSet;
import com.kcalgoal.workout.WorkoutSetRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CoachService {

    private final WorkoutSetRepository sets;
    private final ExerciseService exercises;
    private final UserClock clock;

    public CoachService(WorkoutSetRepository sets, ExerciseService exercises, UserClock clock) {
        this.sets = sets;
        this.exercises = exercises;
        this.clock = clock;
    }

    /** What to try next time for one exercise, based on the most recent training day. */
    @Transactional(readOnly = true)
    public CoachDtos.SuggestionResponse suggestion(UUID userId, UUID exerciseId) {
        Exercise ex = exercises.get(userId, exerciseId);
        List<WorkoutSet> recent = sets.history(userId, exerciseId, PageRequest.of(0, 60));
        if (recent.isEmpty()) {
            return new CoachDtos.SuggestionResponse(ex.getId().toString(), ex.getName(), null, null, null, null,
                    "No history for " + ex.getName() + " yet. Start with a light weight and focus on good form.");
        }
        LocalDate lastDay = recent.get(0).getPerformedOn();
        List<WorkoutSet> lastSession = recent.stream().filter(s -> s.getPerformedOn().equals(lastDay)).toList();
        BigDecimal top = lastSession.stream().map(WorkoutSet::getWeightKg).max(BigDecimal::compareTo).orElseThrow();
        List<Integer> repsAtTop = lastSession.stream().filter(s -> s.getWeightKg().compareTo(top) == 0)
                .map(WorkoutSet::getReps).toList();
        CoachRules.Suggestion s = CoachRules.next(top, repsAtTop);
        return new CoachDtos.SuggestionResponse(ex.getId().toString(), ex.getName(), lastDay, top, s.weightKg(),
                s.reps(), s.message());
    }

    /** Which muscle groups were trained recently and which were not. ?days=14 (7 to 90). */
    @Transactional(readOnly = true)
    public CoachDtos.BalanceResponse balance(UUID userId, Integer days) {
        int n = days == null ? 14 : days;
        if (n < 7 || n > 90) {
            throw ApiException.invalidField("days", "Choose between 7 and 90 days.");
        }
        LocalDate from = clock.today(userId).minusDays(n - 1L);
        Map<MuscleGroup, Integer> counts = new EnumMap<>(MuscleGroup.class);
        Map<MuscleGroup, BigDecimal> volumes = new EnumMap<>(MuscleGroup.class);
        for (WorkoutSet s : sets.since(userId, from)) {
            counts.merge(s.getMuscleGroup(), 1, Integer::sum);
            volumes.merge(s.getMuscleGroup(), WorkoutMath.volume(s.getWeightKg(), s.getReps()), BigDecimal::add);
        }
        List<WorkoutDtos.GroupStat> trained = new ArrayList<>();
        counts.forEach((g, c) -> trained.add(new WorkoutDtos.GroupStat(g, c, volumes.get(g))));
        List<MuscleGroup> notTrained = CoachRules.untrained(counts.keySet());
        return new CoachDtos.BalanceResponse(n, trained, notTrained,
                CoachRules.balanceMessage(trained.size(), notTrained, n));
    }
}
