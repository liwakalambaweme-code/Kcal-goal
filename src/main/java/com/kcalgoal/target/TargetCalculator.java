package com.kcalgoal.target;

import com.kcalgoal.goal.WeightObjective;
import com.kcalgoal.profile.ActivityLevel;
import com.kcalgoal.profile.AgeBand;
import com.kcalgoal.profile.BodyChecks;
import com.kcalgoal.profile.Sex;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Works out calorie, macro and water targets.
 * Resting energy: Mifflin-St Jeor. Daily energy: resting x activity factor.
 * Weight change uses about 7700 kcal per kg.
 */
public final class TargetCalculator {

    public record Input(int age, AgeBand band, Sex sex, BigDecimal heightCm, BigDecimal weightKg,
                        ActivityLevel activity, WeightObjective objective, boolean buildMuscle,
                        BigDecimal weeklyRateKg, Integer manualKcal) {}

    private static final double KCAL_PER_KG = 7700.0;

    private TargetCalculator() {}

    public static int floorFor(Sex sex) {
        return switch (sex) {
            case MALE -> 1500;
            case FEMALE -> 1200;
            case OTHER -> 1350;
        };
    }

    public static int bmr(int age, Sex sex, BigDecimal heightCm, BigDecimal weightKg) {
        double s = switch (sex) { case MALE -> 5; case FEMALE -> -161; case OTHER -> -78; };
        return (int) Math.round(10 * weightKg.doubleValue() + 6.25 * heightCm.doubleValue() - 5 * age + s);
    }

    public static NutritionTargets calculate(Input in) {
        List<String> notes = new ArrayList<>();
        boolean restricted = in.band() == AgeBand.TEEN;
        double weight = in.weightKg().doubleValue();
        int bmr = bmr(in.age(), in.sex(), in.heightCm(), in.weightKg());
        int tdee = (int) Math.round(bmr * in.activity().factor());
        double bmi = BodyChecks.bmi(in.weightKg(), in.heightCm()).doubleValue();

        double kcal = tdee;
        WeightObjective obj = in.objective();
        if (obj == WeightObjective.LOSE_WEIGHT) {
            if (restricted) {
                notes.add("Under 18: calories are kept at maintenance, with no deficit.");
            } else {
                double rate = in.weeklyRateKg() != null ? in.weeklyRateKg().doubleValue() : 0.5;
                double maxRate = Math.min(1.0, 0.01 * weight);
                if (in.age() >= 65) maxRate = Math.min(maxRate, 0.5);
                if (bmi < 22) maxRate = Math.min(maxRate, 0.25);
                rate = Math.max(0.25, Math.min(rate, maxRate));
                double deficit = rate * KCAL_PER_KG / 7.0;
                if (in.buildMuscle()) deficit = Math.min(deficit, 0.20 * tdee);
                kcal = tdee - deficit;
                notes.add("Pace: about " + round1(deficit * 7 / KCAL_PER_KG) + " kg per week.");
            }
        } else if (obj == WeightObjective.GAIN_WEIGHT) {
            double rate = in.weeklyRateKg() != null ? in.weeklyRateKg().doubleValue() : 0.25;
            rate = Math.max(0.1, Math.min(rate, 0.5));
            double surplus = rate * KCAL_PER_KG / 7.0;
            if (restricted) surplus = Math.min(surplus, 250);
            kcal = tdee + surplus;
        } else if (obj == null && in.buildMuscle() && bmi < 27) {
            kcal = tdee * 1.10;
        }

        boolean manual = false;
        if (in.manualKcal() != null) {
            kcal = in.manualKcal();
            manual = true;
            notes.add("You set your own calorie target.");
        } else {
            int floor = floorFor(in.sex());
            if (!restricted && kcal < floor) {
                kcal = floor;
                restricted = true;
                notes.add("Calories are kept at a safe minimum of " + floor + " kcal.");
            }
            kcal = Math.round(kcal / 10.0) * 10.0;
        }
        int kcalInt = (int) Math.round(kcal);

        double factor;
        if (obj == WeightObjective.LOSE_WEIGHT) factor = in.buildMuscle() ? 2.0 : 1.8;
        else if (obj == WeightObjective.GAIN_WEIGHT) factor = 1.6;
        else factor = in.buildMuscle() ? 1.6 : 1.2;
        if (restricted && in.band() == AgeBand.TEEN) factor = Math.min(factor, 1.6);
        double protein = Math.min(weight * factor, weight * 2.2);
        protein = Math.min(protein, 0.35 * kcalInt / 4.0);
        double fat = Math.max(0.25 * kcalInt / 9.0, 0.6 * weight);
        fat = Math.min(fat, 0.35 * kcalInt / 9.0);
        double carbs = Math.max(0, (kcalInt - 4 * protein - 9 * fat) / 4.0);
        if (in.buildMuscle()) {
            notes.add("Protein is set higher to support your training.");
        }

        double water = Math.round(35 * weight / 50.0) * 50.0;
        if (in.activity() == ActivityLevel.ACTIVE || in.activity() == ActivityLevel.VERY_ACTIVE) water += 500;
        water = Math.max(1500, Math.min(4500, water));

        return new NutritionTargets(kcalInt, (int) Math.round(protein), (int) Math.round(carbs),
                (int) Math.round(fat), (int) water, bmr, tdee, manual, restricted, List.copyOf(notes));
    }

    private static String round1(double v) {
        return String.valueOf(Math.round(v * 10) / 10.0);
    }
}