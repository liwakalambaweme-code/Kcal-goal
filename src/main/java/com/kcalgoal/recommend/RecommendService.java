package com.kcalgoal.recommend;

import com.kcalgoal.common.ApiException;
import com.kcalgoal.diary.DiaryDtos;
import com.kcalgoal.diary.DiaryService;
import com.kcalgoal.diary.MealType;
import com.kcalgoal.food.Food;
import com.kcalgoal.food.FoodKind;
import com.kcalgoal.food.FoodRepository;
import com.kcalgoal.goal.Goal;
import com.kcalgoal.goal.GoalService;
import com.kcalgoal.goal.WeightObjective;
import com.kcalgoal.profile.UserClock;
import com.kcalgoal.target.NutritionTargets;
import com.kcalgoal.target.TargetService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Suggests what to eat for a meal from the food database, using what is left of today's calories and the
 * person's goal. It describes foods by their nutrition only and never claims a food builds a muscle.
 */
@Service
public class RecommendService {

    static final int MIN_USEFUL_BUDGET_KCAL = 100;

    private final DiaryService diary;
    private final TargetService targets;
    private final GoalService goals;
    private final FoodRepository foods;
    private final UserClock clock;

    public RecommendService(DiaryService diary, TargetService targets, GoalService goals, FoodRepository foods,
                            UserClock clock) {
        this.diary = diary;
        this.targets = targets;
        this.goals = goals;
        this.foods = foods;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public RecommendDtos.MealRecommendation meal(UUID userId, MealType meal, LocalDate date) {
        LocalDate day = date == null ? clock.today(userId) : date;
        TargetService.Result r = targets.targetsFor(userId);
        NutritionTargets t = r.targets();
        if (t == null) {
            throw ApiException.conflict("PROFILE_INCOMPLETE",
                    "Finish your profile first. Still needed: " + String.join(", ", r.missing()) + ".");
        }
        Optional<Goal> goal = goals.current(userId);
        MealPlanner.Style style = styleOf(goal);
        boolean highProtein = goal.map(Goal::isBuildMuscle).orElse(false);

        DiaryDtos.DayResponse eaten = diary.day(userId, day);
        double eatenToday = eaten.totals().kcal().doubleValue();
        double eatenInMeal = eaten.meals().stream().filter(s -> s.meal() == meal)
                .mapToDouble(s -> s.totals().kcal().doubleValue()).sum();
        double remainingToday = Math.max(0, t.kcal() - eatenToday);
        double mealShare = t.kcal() * MealPlanner.shareFor(meal);
        double budget = Math.min(Math.max(0, mealShare - eatenInMeal), remainingToday);

        if (budget < MIN_USEFUL_BUDGET_KCAL) {
            String why = remainingToday < MIN_USEFUL_BUDGET_KCAL
                    ? "You have reached today's calorie target. Nothing more is needed today."
                    : "You have already logged enough for this meal.";
            return new RecommendDtos.MealRecommendation(day, meal, style, (int) Math.round(budget),
                    (int) Math.round(remainingToday), List.of(), totals(List.of()), why);
        }

        List<MealPlanner.Candidate> pool = new ArrayList<>();
        for (Food f : foods.searchKind(userId, "%%", FoodKind.FOOD, PageRequest.of(0, 500))) {
            if (f.isRecommendable()) {
                pool.add(new MealPlanner.Candidate(f.getId(), f.getName(), f.getServingLabel(), f.getKcal().doubleValue(),
                        f.getProteinG().doubleValue(), f.getCarbsG().doubleValue(), f.getFatG().doubleValue()));
            }
        }
        Set<UUID> eatenIds = new HashSet<>();
        eaten.entries().forEach(e -> {
            if (e.foodId() != null) {
                eatenIds.add(UUID.fromString(e.foodId()));
            }
        });

        List<MealPlanner.Slot> slots = MealPlanner.plan(meal, budget, style, highProtein, pool, eatenIds);
        List<RecommendDtos.Suggestion> items = new ArrayList<>();
        List<MealPlanner.Pick> mains = new ArrayList<>();
        for (MealPlanner.Slot s : slots) {
            mains.add(s.main());
            items.add(new RecommendDtos.Suggestion(s.role(), item(s.main(), style),
                    s.alternatives().stream().map(a -> item(a, style)).toList()));
        }
        String message = items.isEmpty() ? "No suitable foods were found." : "Suggested from the foods available to you. "
                + "Any item can be swapped for one of its alternatives.";
        return new RecommendDtos.MealRecommendation(day, meal, style, (int) Math.round(budget),
                (int) Math.round(remainingToday), items, totals(mains), message);
    }

    private static MealPlanner.Style styleOf(Optional<Goal> goal) {
        if (goal.isEmpty()) {
            return MealPlanner.Style.MAINTAIN;
        }
        WeightObjective o = goal.get().getWeightObjective();
        if (o == WeightObjective.LOSE_WEIGHT) {
            return MealPlanner.Style.LOSE;
        }
        if (o == WeightObjective.GAIN_WEIGHT) {
            return MealPlanner.Style.GAIN;
        }
        return MealPlanner.Style.MAINTAIN;
    }

    private static RecommendDtos.Item item(MealPlanner.Pick p, MealPlanner.Style style) {
        return new RecommendDtos.Item(p.food().id().toString(), p.food().name(), p.food().servingLabel(),
                one(p.servings()), one(p.kcal()), one(p.proteinG()), one(p.carbsG()), one(p.fatG()),
                reason(p.role(), style));
    }

    private static String reason(MealPlanner.Role role, MealPlanner.Style style) {
        return switch (role) {
            case PROTEIN -> style == MealPlanner.Style.LOSE
                    ? "High in protein for few calories, which keeps a meal filling."
                    : "A good source of protein for its calories.";
            case CARB -> style == MealPlanner.Style.GAIN
                    ? "Energy-dense carbohydrates to help you reach your calorie goal."
                    : "Carbohydrates for steady energy.";
            case SIDE -> "Light and filling, and adds variety to the plate.";
            case FAT -> "Compact energy from fats.";
            case MIXED -> "A balanced mix of protein and carbohydrates.";
        };
    }

    private static DiaryDtos.Totals totals(List<MealPlanner.Pick> picks) {
        double k = 0, p = 0, c = 0, f = 0;
        for (MealPlanner.Pick x : picks) {
            k += x.kcal();
            p += x.proteinG();
            c += x.carbsG();
            f += x.fatG();
        }
        return new DiaryDtos.Totals(one(k), one(p), one(c), one(f));
    }

    private static BigDecimal one(double v) {
        return BigDecimal.valueOf(v).setScale(1, RoundingMode.HALF_UP);
    }
}
