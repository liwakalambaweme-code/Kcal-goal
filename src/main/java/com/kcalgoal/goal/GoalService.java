package com.kcalgoal.goal;

import com.kcalgoal.common.ApiException;
import com.kcalgoal.profile.AgeBand;
import com.kcalgoal.profile.AgePolicy;
import com.kcalgoal.profile.UserClock;
import com.kcalgoal.profile.UserProfile;
import com.kcalgoal.profile.UserProfileRepository;
import com.kcalgoal.weight.WeightEntry;
import com.kcalgoal.weight.WeightEntryRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GoalService {

    private final GoalRepository goals;
    private final UserProfileRepository profiles;
    private final WeightEntryRepository weights;
    private final UserClock clock;

    public GoalService(GoalRepository goals, UserProfileRepository profiles, WeightEntryRepository weights, UserClock clock) {
        this.goals = goals;
        this.profiles = profiles;
        this.weights = weights;
        this.clock = clock;
    }

    @Transactional
    public Goal setGoal(UUID userId, WeightObjective objective, boolean buildMuscle, Set<MuscleGroup> focus,
                        BigDecimal targetKg, BigDecimal rateKg) {
        boolean muscle = buildMuscle || !focus.isEmpty();
        UserProfile profile = profiles.findById(userId).orElse(null);
        AgeBand band = null;
        BigDecimal height = null;
        if (profile != null) {
            height = profile.getHeightCm();
            if (profile.getDateOfBirth() != null) {
                band = AgePolicy.bandFor(AgePolicy.ageOn(profile.getDateOfBirth(), clock.today(userId)));
            }
        }
        BigDecimal current = weights.newestFirst(userId, PageRequest.of(0, 1)).stream()
                .findFirst().map(WeightEntry::getWeightKg).orElse(null);
        if (objective == WeightObjective.MAINTAIN_WEIGHT) {
            targetKg = null;
            rateKg = null;
        }
        GoalRules.check(objective, muscle, band, height, current, targetKg, rateKg);

        Instant now = Instant.now();
        goals.findActive(userId).ifPresent(old -> {
            old.end(GoalStatus.REPLACED, now);
            goals.saveAndFlush(old);
        });
        return goals.save(new Goal(userId, objective, muscle, focus, current, targetKg, rateKg, now));
    }

    @Transactional(readOnly = true)
    public Optional<Goal> current(UUID userId) {
        return goals.findActive(userId);
    }

    @Transactional(readOnly = true)
    public List<Goal> history(UUID userId) {
        return goals.history(userId);
    }

    @Transactional
    public void cancel(UUID userId) {
        Goal g = goals.findActive(userId)
                .orElseThrow(() -> ApiException.notFound("NO_ACTIVE_GOAL", "You do not have an active goal."));
        g.end(GoalStatus.CANCELLED, Instant.now());
        goals.save(g);
    }

    public static Set<MuscleGroup> focusOf(List<MuscleGroup> list) {
        return list == null || list.isEmpty() ? EnumSet.noneOf(MuscleGroup.class) : EnumSet.copyOf(list);
    }
}