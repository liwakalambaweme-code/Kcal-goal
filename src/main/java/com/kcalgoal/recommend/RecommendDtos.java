package com.kcalgoal.recommend;

import com.kcalgoal.diary.DiaryDtos;
import com.kcalgoal.diary.MealType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class RecommendDtos {

    private RecommendDtos() {}

    public record Item(String foodId, String name, String servingLabel, BigDecimal servings, BigDecimal kcal,
                       BigDecimal proteinG, BigDecimal carbsG, BigDecimal fatG, String reason) {}

    /** One part of the plate: a main choice and swaps that do the same job. */
    public record Suggestion(MealPlanner.Role role, Item item, List<Item> alternatives) {}

    /** items is empty (and message says why) when there is nothing left to suggest for this meal. */
    public record MealRecommendation(LocalDate date, MealType meal, MealPlanner.Style goalStyle, int budgetKcal,
                                     int remainingKcalToday, List<Suggestion> items, DiaryDtos.Totals total,
                                     String message) {}
}
