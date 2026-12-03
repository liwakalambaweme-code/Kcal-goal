package com.kcalgoal.exercise;

import com.kcalgoal.common.ApiException;
import com.kcalgoal.goal.MuscleGroup;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExerciseService {

    static final int MAX_CUSTOM_EXERCISES = 100;

    private final ExerciseRepository exercises;

    public ExerciseService(ExerciseRepository exercises) {
        this.exercises = exercises;
    }

    /** Every muscle group with how many exercises it has (catalogue plus this person's own). */
    @Transactional(readOnly = true)
    public List<ExerciseDtos.GroupCount> groups(UUID userId) {
        Map<MuscleGroup, Integer> counts = new EnumMap<>(MuscleGroup.class);
        for (MuscleGroup g : MuscleGroup.values()) {
            counts.put(g, 0);
        }
        for (Exercise e : exercises.allVisible(userId)) {
            counts.merge(e.getMuscleGroup(), 1, Integer::sum);
        }
        List<ExerciseDtos.GroupCount> out = new ArrayList<>();
        counts.forEach((g, n) -> out.add(new ExerciseDtos.GroupCount(g, n)));
        return out;
    }

    @Transactional(readOnly = true)
    public List<Exercise> list(UUID userId, MuscleGroup group, String text) {
        String clean = text == null ? "" : text.trim().toLowerCase().replace("%", "").replace("_", "");
        String pattern = "%" + clean + "%";
        return group == null ? exercises.search(userId, pattern) : exercises.searchGroup(userId, group, pattern);
    }

    @Transactional(readOnly = true)
    public Exercise get(UUID userId, UUID exerciseId) {
        return exercises.findVisible(exerciseId, userId)
                .orElseThrow(() -> ApiException.notFound("EXERCISE_NOT_FOUND", "That exercise was not found."));
    }

    @Transactional
    public Exercise create(UUID userId, ExerciseDtos.CreateExerciseRequest r) {
        if (exercises.countByOwnerUserId(userId) >= MAX_CUSTOM_EXERCISES) {
            throw ApiException.conflict("CUSTOM_EXERCISE_LIMIT",
                    "You have reached the limit of " + MAX_CUSTOM_EXERCISES + " custom exercises.");
        }
        List<MuscleGroup> secondary = r.secondaryGroups() == null ? List.of()
                : r.secondaryGroups().stream().filter(g -> g != null && g != r.muscleGroup()).distinct().toList();
        return exercises.save(new Exercise(userId, r.name().trim(), r.muscleGroup(), clean(r.focus()), secondary,
                clean(r.equipment()), clean(r.description())));
    }

    @Transactional
    public void delete(UUID userId, UUID exerciseId) {
        Exercise e = get(userId, exerciseId);
        if (!e.isCustom()) {
            throw ApiException.forbidden("CATALOGUE_EXERCISE", "Built-in exercises cannot be deleted.");
        }
        exercises.delete(e);
    }

    private static String clean(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
