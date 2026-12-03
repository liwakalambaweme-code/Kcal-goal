package com.kcalgoal.exercise;

import com.kcalgoal.goal.MuscleGroup;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public final class ExerciseDtos {

    private ExerciseDtos() {}

    public record ExerciseView(String id, String name, MuscleGroup muscleGroup, String focus,
                               List<MuscleGroup> secondaryGroups, String equipment, String description,
                               List<String> instructions, boolean custom) {
        public static ExerciseView of(Exercise e) {
            return new ExerciseView(e.getId().toString(), e.getName(), e.getMuscleGroup(), e.getFocus(),
                    e.secondaryList(), e.getEquipment(), e.getDescription(), e.steps(), e.isCustom());
        }
    }

    public record GroupCount(MuscleGroup muscleGroup, int exercises) {}

    public record CreateExerciseRequest(
            @NotBlank(message = "Enter the exercise name.") @Size(max = 80, message = "Keep the name under 80 characters.") String name,
            @NotNull(message = "Choose the main muscle group.") MuscleGroup muscleGroup,
            @Size(max = 40, message = "Keep the focus under 40 characters.") String focus,
            List<MuscleGroup> secondaryGroups,
            @Size(max = 60, message = "Keep the equipment under 60 characters.") String equipment,
            @Size(max = 400, message = "Keep the description under 400 characters.") String description) {}
}
