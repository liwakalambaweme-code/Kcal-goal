package com.kcalgoal.weight;

import com.kcalgoal.achievement.Achievement;
import com.kcalgoal.achievement.AchievementService;
import com.kcalgoal.common.ApiException;
import com.kcalgoal.goal.Goal;
import com.kcalgoal.goal.GoalRepository;
import com.kcalgoal.profile.BodyChecks;
import com.kcalgoal.profile.UserClock;
import com.kcalgoal.profile.UserProfile;
import com.kcalgoal.profile.UserProfileRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WeightService {

    public record Saved(WeightEntry entry, List<Achievement> newAchievements) {}

    private final WeightEntryRepository weights;
    private final UserProfileRepository profiles;
    private final UserClock clock;
    private final AchievementService achievements;
    private final GoalRepository goals;

    public WeightService(WeightEntryRepository weights, UserProfileRepository profiles, UserClock clock,
                         AchievementService achievements, GoalRepository goals) {
        this.weights = weights;
        this.profiles = profiles;
        this.clock = clock;
        this.achievements = achievements;
        this.goals = goals;
    }

    /** Saves (or replaces) the weigh-in for a day, after sanity checks. */
    @Transactional
    public Saved record(UUID userId, BigDecimal kg, LocalDate date, String note, WeightSource source, boolean confirmUnusual) {
        LocalDate today = clock.today(userId);
        LocalDate day = date == null ? today : date;
        if (day.isAfter(today)) {
            throw ApiException.invalidField("date", "The date cannot be in the future.");
        }
        if (day.isBefore(LocalDate.of(1990, 1, 1))) {
            throw ApiException.invalidField("date", "That date is too far in the past.");
        }
        String impossible = BodyChecks.impossibleWeight(kg);
        if (impossible != null) {
            throw ApiException.invalidField("weight", impossible);
        }
        if (!confirmUnusual) {
            UserProfile profile = profiles.findById(userId).orElse(null);
            BigDecimal height = profile == null ? null : profile.getHeightCm();
            String warning = BodyChecks.unusualWeight(kg, height);
            if (warning == null) {
                List<WeightEntry> prev = weights.before(userId, day, PageRequest.of(0, 1));
                if (!prev.isEmpty()) {
                    warning = BodyChecks.rapidChange(prev.get(0).getWeightKg(), prev.get(0).getEntryDate(), kg, day);
                }
            }
            if (warning != null) {
                throw ApiException.confirmationRequired("weight", warning);
            }
        }
        WeightEntry entry = weights.findForDate(userId, day).orElse(null);
        if (entry == null) {
            entry = new WeightEntry(userId, day, kg, note, source);
        } else {
            entry.replaceWith(kg, note, source);
        }
        entry = weights.saveAndFlush(entry);
        return new Saved(entry, achievements.evaluate(userId));
    }

    @Transactional(readOnly = true)
    public List<WeightEntry> range(UUID userId, LocalDate from, LocalDate to) {
        LocalDate end = to == null ? clock.today(userId) : to;
        LocalDate start = from == null ? end.minusDays(90) : from;
        return weights.between(userId, start, end);
    }

    @Transactional(readOnly = true)
    public Optional<WeightEntry> latest(UUID userId) {
        return weights.newestFirst(userId, PageRequest.of(0, 1)).stream().findFirst();
    }

    @Transactional
    public void delete(UUID userId, UUID entryId) {
        WeightEntry e = weights.findOwned(entryId, userId)
                .orElseThrow(() -> ApiException.notFound("NOT_FOUND", "That weight entry was not found."));
        weights.delete(e);
    }

    @Transactional(readOnly = true)
    public WeightDtos.ProgressResponse progress(UUID userId) {
        List<WeightEntry> all = weights.since(userId, LocalDate.of(1990, 1, 1));
        if (all.isEmpty()) {
            return new WeightDtos.ProgressResponse(null, null, null, null, null, null, 0);
        }
        BigDecimal first = all.get(0).getWeightKg();
        BigDecimal current = all.get(all.size() - 1).getWeightKg();
        Goal goal = goals.findActive(userId).orElse(null);
        BigDecimal gStart = goal == null ? null : goal.getStartWeightKg();
        BigDecimal target = goal == null ? null : goal.getTargetWeightKg();
        Integer percent = null;
        if (gStart != null && target != null && gStart.compareTo(target) != 0) {
            double done = current.subtract(gStart).doubleValue() / target.subtract(gStart).doubleValue();
            percent = (int) Math.max(0, Math.min(100, Math.round(done * 100)));
        }
        return new WeightDtos.ProgressResponse(first, current, current.subtract(first), gStart, target, percent, all.size());
    }
}