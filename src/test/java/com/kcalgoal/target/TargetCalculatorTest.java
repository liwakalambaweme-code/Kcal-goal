package com.kcalgoal.target;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.kcalgoal.achievement.MilestonePlanner;
import com.kcalgoal.goal.GoalRules;
import com.kcalgoal.goal.WeightObjective;
import com.kcalgoal.common.ApiException;
import com.kcalgoal.profile.ActivityLevel;
import com.kcalgoal.profile.AgeBand;
import com.kcalgoal.profile.BodyChecks;
import com.kcalgoal.profile.Measurements;
import com.kcalgoal.profile.Sex;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class TargetCalculatorTest {

    private static BigDecimal d(String v) { return new BigDecimal(v); }

    private static TargetCalculator.Input input(Sex sex, int age, String h, String w, ActivityLevel a,
                                                WeightObjective o, boolean muscle, Integer manual) {
        return new TargetCalculator.Input(age, age < 18 ? AgeBand.TEEN : AgeBand.ADULT, sex, d(h), d(w), a, o, muscle, null, manual);
    }

    @Test
    void restingEnergyMatchesMifflinStJeor() {
        // 10*80 + 6.25*180 - 5*30 + 5 = 1780
        assertEquals(1780, TargetCalculator.bmr(30, Sex.MALE, d("180"), d("80")));
        // 10*60 + 6.25*165 - 5*25 - 161 = 1345.25
        assertEquals(1345, TargetCalculator.bmr(25, Sex.FEMALE, d("165"), d("60")));
    }

    @Test
    void maintenanceEqualsDailyEnergy() {
        var t = TargetCalculator.calculate(input(Sex.MALE, 30, "180", "80", ActivityLevel.MODERATE, WeightObjective.MAINTAIN_WEIGHT, false, null));
        assertEquals(2759, t.tdee());
        assertEquals(2760, t.kcal());
        assertFalse(t.restricted());
    }

    @Test
    void weightLossCreatesDeficitAndKeepsProtein() {
        var t = TargetCalculator.calculate(input(Sex.MALE, 30, "180", "90", ActivityLevel.MODERATE, WeightObjective.LOSE_WEIGHT, false, null));
        assertTrue(t.kcal() < t.tdee() - 400);
        assertEquals(162, t.proteinG());
        assertTrue(t.carbsG() > 0);
    }

    @Test
    void lossNeverGoesBelowSafeMinimum() {
        var t = TargetCalculator.calculate(input(Sex.FEMALE, 40, "155", "55", ActivityLevel.SEDENTARY, WeightObjective.LOSE_WEIGHT, false, null));
        assertTrue(t.kcal() >= 1200);
    }

    @Test
    void teenGetsNoDeficit() {
        var t = TargetCalculator.calculate(input(Sex.MALE, 16, "175", "70", ActivityLevel.MODERATE, WeightObjective.LOSE_WEIGHT, false, null));
        assertEquals(t.tdee(), t.kcal(), 10);
        assertTrue(t.restricted());
    }

    @Test
    void weightGainAddsSurplus() {
        var t = TargetCalculator.calculate(input(Sex.MALE, 25, "178", "65", ActivityLevel.ACTIVE, WeightObjective.GAIN_WEIGHT, true, null));
        assertTrue(t.kcal() > t.tdee());
    }

    @Test
    void manualTargetIsUsedAsIs() {
        var t = TargetCalculator.calculate(input(Sex.FEMALE, 30, "165", "60", ActivityLevel.LIGHT, null, false, 1800));
        assertEquals(1800, t.kcal());
        assertTrue(t.manual());
    }

    @Test
    void macrosAddUpToCalories() {
        var t = TargetCalculator.calculate(input(Sex.MALE, 30, "180", "80", ActivityLevel.MODERATE, WeightObjective.MAINTAIN_WEIGHT, true, null));
        int total = t.proteinG() * 4 + t.carbsG() * 4 + t.fatG() * 9;
        assertEquals(t.kcal(), total, 25);
    }

    @Test
    void unitsConvert() {
        assertEquals(0, d("177.8").compareTo(Measurements.inchesToCm(d("70"))));
        assertEquals(0, d("68.04").compareTo(Measurements.lbToKg(d("150"))));
        var fi = Measurements.cmToFeetInches(d("177.8"));
        assertEquals(5, fi.feet());
        assertEquals(0, d("10.0").compareTo(fi.inches()));
    }

    @Test
    void unusualValuesAreFlaggedButPossible() {
        assertTrue(BodyChecks.unusualWeight(d("210"), d("177.8")) != null);
        assertTrue(BodyChecks.unusualWeight(d("30"), null) != null);
        assertTrue(BodyChecks.unusualHeight(Measurements.feetToCm(d("18"))) != null);
        assertTrue(BodyChecks.impossibleHeight(Measurements.feetToCm(d("18"))) == null);
        assertTrue(BodyChecks.unusualWeight(d("75"), d("177.8")) == null);
        assertTrue(BodyChecks.rapidChange(d("80"), LocalDate.of(2026, 1, 1), d("75"), LocalDate.of(2026, 1, 2)) != null);
        assertTrue(BodyChecks.rapidChange(d("80"), LocalDate.of(2026, 1, 1), d("79.5"), LocalDate.of(2026, 1, 2)) == null);
    }

    @Test
    void goalRulesProtectTeensAndLeanPeople() {
        ApiException teen = org.junit.jupiter.api.Assertions.assertThrows(ApiException.class,
                () -> GoalRules.check(WeightObjective.LOSE_WEIGHT, false, AgeBand.TEEN, null, null, null, null));
        assertEquals("GOAL_NOT_AVAILABLE_FOR_AGE", teen.getCode());
        ApiException lean = org.junit.jupiter.api.Assertions.assertThrows(ApiException.class,
                () -> GoalRules.check(WeightObjective.LOSE_WEIGHT, false, AgeBand.ADULT, d("180"), d("55"), null, null));
        assertEquals("GOAL_NOT_SUITABLE", lean.getCode());
        ApiException wrongWay = org.junit.jupiter.api.Assertions.assertThrows(ApiException.class,
                () -> GoalRules.check(WeightObjective.LOSE_WEIGHT, false, AgeBand.ADULT, d("175"), d("80"), d("85"), null));
        assertEquals("VALIDATION_FAILED", wrongWay.getCode());
        GoalRules.check(WeightObjective.LOSE_WEIGHT, false, AgeBand.ADULT, d("175"), d("85"), d("75"), d("0.5"));
    }

    @Test
    void milestonesAreReachedInOrder() {
        assertEquals(0, MilestonePlanner.reached(d("0.9")).size());
        assertEquals(3, MilestonePlanner.reached(d("5.2")).size());
        assertEquals(0, d("4").compareTo(MilestonePlanner.progress(WeightObjective.LOSE_WEIGHT, d("84"), d("80"))));
        assertTrue(MilestonePlanner.goalReached(WeightObjective.LOSE_WEIGHT, d("75"), d("74.9")));
        assertFalse(MilestonePlanner.goalReached(WeightObjective.GAIN_WEIGHT, d("75"), d("74.9")));
    }
}