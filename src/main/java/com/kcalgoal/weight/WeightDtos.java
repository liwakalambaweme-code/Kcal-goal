package com.kcalgoal.weight;

import com.kcalgoal.achievement.Achievement;
import com.kcalgoal.profile.Measurements;
import com.kcalgoal.profile.WeightUnit;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class WeightDtos {

    private WeightDtos() {}

    /** A weight as typed: a number and the unit it is in. */
    public record WeightInput(
            @NotNull(message = "Enter a weight.") @DecimalMin(value = "0.01", message = "Enter a weight.") BigDecimal value,
            @NotNull(message = "Choose kg or lb.") WeightUnit unit) {

        public BigDecimal toKg() {
            return unit == WeightUnit.LB ? Measurements.lbToKg(value) : value.setScale(2, java.math.RoundingMode.HALF_UP);
        }
    }

    public record RecordWeightRequest(
            @NotNull @Valid WeightInput weight,
            LocalDate date,
            @Size(max = 200, message = "Keep the note under 200 characters.") String note,
            Boolean confirmUnusual) {}

    public record WeightView(String id, LocalDate date, BigDecimal weightKg, BigDecimal weightLb, String note, String source) {
        static WeightView of(WeightEntry e) {
            return new WeightView(e.getId().toString(), e.getEntryDate(), e.getWeightKg(),
                    Measurements.kgToLb(e.getWeightKg()), e.getNote(), e.getSource().name());
        }
    }

    public record AchievementView(String type, BigDecimal milestoneKg, BigDecimal weightKg, LocalDate achievedOn) {
        static AchievementView of(Achievement a) {
            return new AchievementView(a.getType().name(), a.getMilestoneKg(), a.getWeightKg(), a.getAchievedOn());
        }
    }

    public record RecordWeightResponse(WeightView entry, List<AchievementView> newAchievements) {}

    public record ProgressResponse(BigDecimal firstWeightKg, BigDecimal currentWeightKg, BigDecimal changeKg,
                                   BigDecimal goalStartWeightKg, BigDecimal targetWeightKg, Integer goalPercent,
                                   int entryCount) {}
}