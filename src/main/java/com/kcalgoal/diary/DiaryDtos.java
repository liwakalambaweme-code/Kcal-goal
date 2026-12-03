package com.kcalgoal.diary;

import com.kcalgoal.food.FoodKind;
import com.kcalgoal.target.NutritionTargets;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class DiaryDtos {

    private DiaryDtos() {}

    public record AddEntryRequest(
            @NotNull(message = "Choose a food.") UUID foodId,
            @NotNull(message = "Choose a meal.") MealType meal,
            @NotNull(message = "Enter how many servings.") @DecimalMin(value = "0.01", message = "Enter how many servings.") BigDecimal servings,
            LocalDate date,
            Boolean confirmUnusual) {}

    /** Send only what changes. */
    public record UpdateEntryRequest(MealType meal, BigDecimal servings, Boolean confirmUnusual) {}

    public record Totals(BigDecimal kcal, BigDecimal proteinG, BigDecimal carbsG, BigDecimal fatG) {}

    public record EntryView(String id, LocalDate date, MealType meal, String foodId, String foodName, String brand,
                            FoodKind kind, String servingLabel, BigDecimal servings, Totals perServing, Totals total) {}

    public record MealSection(MealType meal, int entryCount, Totals totals) {}

    public record DayResponse(LocalDate date, List<EntryView> entries, List<MealSection> meals, Totals totals) {}

    public record AddWaterRequest(
            @NotNull(message = "Enter the amount in ml.") Integer ml,
            LocalDate date,
            Boolean confirmUnusual) {}

    public record WaterView(String id, LocalDate date, int ml, Instant loggedAt) {}

    public record WaterDay(LocalDate date, int totalMl, List<WaterView> entries) {}

    public record WaterProgress(int consumedMl, int targetMl, boolean targetIsDefault, int percent) {}

    /** targets is null (and targetStatus INCOMPLETE) until the profile has what is needed to work them out. */
    public record SummaryResponse(LocalDate date, Totals consumed, String targetStatus, List<String> missingForTargets,
                                  NutritionTargets targets, Totals remaining, Integer kcalPercent,
                                  WaterProgress water, int entryCount) {}
}