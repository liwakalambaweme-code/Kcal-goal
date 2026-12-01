package com.kcalgoal.achievement;

import com.kcalgoal.goal.Goal;
import com.kcalgoal.goal.GoalRepository;
import com.kcalgoal.goal.GoalStatus;
import com.kcalgoal.goal.WeightObjective;
import com.kcalgoal.weight.WeightEntry;
import com.kcalgoal.weight.WeightEntryRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Awards weight milestones from recorded weigh-ins only (FR-ACH-005): no entries, no achievements.
 * Progress is measured from the goal's start weight, the first weigh-in once the goal exists.
 */
@Service
public class AchievementService {

    private final GoalRepository goals;
    private final WeightEntryRepository weights;
    private final AchievementRepository achievements;

    public AchievementService(GoalRepository goals, WeightEntryRepository weights, AchievementRepository achievements) {
        this.goals = goals;
        this.weights = weights;
        this.achievements = achievements;
    }

    /** Looks at the active goal and awards anything newly reached. Returns only the new awards. */
    @Transactional
    public List<Achievement> evaluate(UUID userId) {
        List<Achievement> awarded = new ArrayList<>();
        Goal goal = goals.findActive(userId).orElse(null);
        if (goal == null || goal.getWeightObjective() == null
                || goal.getWeightObjective() == WeightObjective.MAINTAIN_WEIGHT) {
            return awarded;
        }
        LocalDate goalStart = goal.getStartedAt().atZone(ZoneOffset.UTC).toLocalDate().minusDays(1);
        List<WeightEntry> entries = weights.since(userId, goalStart);
        if (entries.isEmpty()) {
            return awarded;
        }
        if (goal.getStartWeightKg() == null) {
            goal.setStartWeightKg(entries.get(0).getWeightKg());
            goals.save(goal);
        }
        BigDecimal start = goal.getStartWeightKg();
        Set<String> have = new HashSet<>();
        for (Achievement a : achievements.forGoal(goal.getId())) {
            have.add(a.getType() + ":" + (a.getMilestoneKg() == null ? "" : a.getMilestoneKg().stripTrailingZeros().toPlainString()));
        }
        AchievementType milestoneType = goal.getWeightObjective() == WeightObjective.LOSE_WEIGHT
                ? AchievementType.LOSS_MILESTONE : AchievementType.GAIN_MILESTONE;
        boolean completed = false;
        for (WeightEntry e : entries) {
            BigDecimal change = MilestonePlanner.progress(goal.getWeightObjective(), start, e.getWeightKg());
            for (BigDecimal m : MilestonePlanner.reached(change)) {
                String key = milestoneType + ":" + m.stripTrailingZeros().toPlainString();
                if (have.add(key)) {
                    awarded.add(achievements.save(new Achievement(userId, goal.getId(), milestoneType, m,
                            e.getId(), e.getWeightKg(), e.getEntryDate())));
                }
            }
            if (!completed && MilestonePlanner.goalReached(goal.getWeightObjective(), goal.getTargetWeightKg(), e.getWeightKg())
                    && have.add(AchievementType.GOAL_COMPLETED + ":")) {
                awarded.add(achievements.save(new Achievement(userId, goal.getId(), AchievementType.GOAL_COMPLETED, null,
                        e.getId(), e.getWeightKg(), e.getEntryDate())));
                completed = true;
            }
        }
        if (completed) {
            goal.end(GoalStatus.ACHIEVED, java.time.Instant.now());
            goals.save(goal);
        }
        return awarded;
    }

    @Transactional(readOnly = true)
    public List<Achievement> history(UUID userId) {
        return achievements.history(userId);
    }
}