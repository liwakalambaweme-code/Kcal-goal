package com.kcalgoal.target;

import com.kcalgoal.common.ApiException;
import com.kcalgoal.goal.Goal;
import com.kcalgoal.goal.GoalRepository;
import com.kcalgoal.profile.AgeBand;
import com.kcalgoal.profile.AgePolicy;
import com.kcalgoal.profile.Sex;
import com.kcalgoal.profile.UserClock;
import com.kcalgoal.profile.UserProfile;
import com.kcalgoal.profile.UserProfileRepository;
import com.kcalgoal.weight.WeightEntry;
import com.kcalgoal.weight.WeightEntryRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TargetService {

    /** targets is null when the profile is missing something needed to work them out. */
    public record Result(NutritionTargets targets, List<String> missing, Integer manualKcalTarget) {}

    private final UserProfileRepository profiles;
    private final WeightEntryRepository weights;
    private final GoalRepository goals;
    private final UserClock clock;

    public TargetService(UserProfileRepository profiles, WeightEntryRepository weights, GoalRepository goals, UserClock clock) {
        this.profiles = profiles;
        this.weights = weights;
        this.goals = goals;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Result targetsFor(UUID userId) {
        UserProfile p = profiles.findById(userId).orElse(new UserProfile(userId));
        Optional<BigDecimal> weight = weights.newestFirst(userId, PageRequest.of(0, 1)).stream()
                .findFirst().map(WeightEntry::getWeightKg);
        List<String> missing = new ArrayList<>();
        if (p.getDateOfBirth() == null) missing.add("dateOfBirth");
        if (p.getSex() == null) missing.add("sex");
        if (p.getHeightCm() == null) missing.add("height");
        if (weight.isEmpty()) missing.add("weight");
        if (p.getActivityLevel() == null) missing.add("activityLevel");
        if (!missing.isEmpty()) {
            return new Result(null, missing, p.getManualKcalTarget());
        }
        int age = AgePolicy.ageOn(p.getDateOfBirth(), clock.today(userId));
        Goal goal = goals.findActive(userId).orElse(null);
        var input = new TargetCalculator.Input(age, AgePolicy.bandFor(age), p.getSex(), p.getHeightCm(), weight.get(),
                p.getActivityLevel(), goal == null ? null : goal.getWeightObjective(),
                goal != null && goal.isBuildMuscle(), goal == null ? null : goal.getWeeklyRateKg(), p.getManualKcalTarget());
        return new Result(TargetCalculator.calculate(input), List.of(), p.getManualKcalTarget());
    }

    @Transactional
    public void setManualCalories(UUID userId, int kcal) {
        UserProfile p = profiles.findById(userId).orElseGet(() -> new UserProfile(userId));
        Sex sex = p.getSex();
        int floor = TargetCalculator.floorFor(sex == null ? Sex.FEMALE : sex);
        if (p.getDateOfBirth() != null
                && AgePolicy.bandFor(AgePolicy.ageOn(p.getDateOfBirth(), clock.today(userId))) == AgeBand.TEEN) {
            floor = Math.max(floor, 1600);
        }
        if (kcal < floor || kcal > 6000) {
            throw ApiException.invalidField("kcal", "Choose a target between " + floor + " and 6000 kcal.");
        }
        p.setManualKcalTarget(kcal);
        profiles.save(p);
    }

    @Transactional
    public void clearManualCalories(UUID userId) {
        profiles.findById(userId).ifPresent(p -> {
            p.setManualKcalTarget(null);
            profiles.save(p);
        });
    }
}