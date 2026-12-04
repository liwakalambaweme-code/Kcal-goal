package com.kcalgoal.energy;

import com.kcalgoal.common.ApiException;
import com.kcalgoal.device.DeviceDtos;
import com.kcalgoal.device.StepService;
import com.kcalgoal.diary.DiaryService;
import com.kcalgoal.profile.UserClock;
import com.kcalgoal.target.NutritionTargets;
import com.kcalgoal.target.TargetService;
import com.kcalgoal.weight.WeightEntry;
import com.kcalgoal.weight.WeightEntryRepository;
import com.kcalgoal.workout.Workout;
import com.kcalgoal.workout.WorkoutRepository;
import com.kcalgoal.workout.WorkoutStatus;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** How much energy was used in a day (resting + walking + workouts) next to how much was eaten. */
@Service
public class EnergyService {

    private final TargetService targets;
    private final StepService steps;
    private final DiaryService diary;
    private final WorkoutRepository workouts;
    private final WeightEntryRepository weights;
    private final UserClock clock;

    public EnergyService(TargetService targets, StepService steps, DiaryService diary, WorkoutRepository workouts,
                         WeightEntryRepository weights, UserClock clock) {
        this.targets = targets;
        this.steps = steps;
        this.diary = diary;
        this.workouts = workouts;
        this.weights = weights;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public EnergyDtos.EnergyResponse day(UUID userId, LocalDate date) {
        LocalDate day = date == null ? clock.today(userId) : date;
        TargetService.Result r = targets.targetsFor(userId);
        NutritionTargets t = r.targets();
        if (t == null) {
            throw ApiException.conflict("PROFILE_INCOMPLETE",
                    "Finish your profile first. Still needed: " + String.join(", ", r.missing()) + ".");
        }
        double weightKg = weights.newestFirst(userId, PageRequest.of(0, 1)).stream().findFirst()
                .map(WeightEntry::getWeightKg).orElseThrow().doubleValue();

        DeviceDtos.DaySteps walked = steps.day(userId, day);
        long workoutSeconds = 0;
        for (Workout w : workouts.onDay(userId, WorkoutStatus.COMPLETED, day)) {
            workoutSeconds += w.getDurationSeconds() == null ? 0 : w.getDurationSeconds();
        }
        int workoutKcal = (int) Math.round(EnergyMath.workoutNetKcal(weightKg, workoutSeconds));
        int resting = t.bmr();
        int total = resting + walked.walkingKcal() + workoutKcal;
        int consumed = (int) Math.round(diary.day(userId, day).totals().kcal().doubleValue());
        return new EnergyDtos.EnergyResponse(day, resting, walked.walkingKcal(), workoutKcal, total, consumed,
                consumed - total, walked.steps(), walked.distanceKm(), (int) (workoutSeconds / 60),
                "Estimates for the whole day. Walking and workouts are counted above resting energy, "
                        + "so nothing is counted twice.");
    }
}
