package com.kcalgoal.goal;

import com.kcalgoal.common.ApiException;
import com.kcalgoal.profile.AgeBand;
import com.kcalgoal.profile.BodyChecks;
import java.math.BigDecimal;

/** Safety rules for choosing a goal: no weight-loss push for teens or for people who are already lean. */
public final class GoalRules {

    private static final BigDecimal LEAN_BMI = new BigDecimal("18.5");
    private static final BigDecimal OBESE_BMI = new BigDecimal("30");

    private GoalRules() {}

    /** Any of ageBand, heightCm, currentKg, targetKg, rateKg may be null when unknown. */
    public static void check(WeightObjective objective, boolean buildMuscle, AgeBand ageBand,
                             BigDecimal heightCm, BigDecimal currentKg, BigDecimal targetKg, BigDecimal rateKg) {
        if (objective == null && !buildMuscle) {
            throw ApiException.badRequest("GOAL_REQUIRED", "Choose at least one goal.");
        }
        if (objective == WeightObjective.LOSE_WEIGHT && ageBand == AgeBand.TEEN) {
            throw ApiException.forbidden("GOAL_NOT_AVAILABLE_FOR_AGE",
                    "Weight loss goals are not offered under 18. You can choose to maintain your weight or build "
                            + "strength instead, and a doctor can advise on anything else.");
        }
        BigDecimal bmi = (heightCm != null && currentKg != null) ? BodyChecks.bmi(currentKg, heightCm) : null;
        if (objective == WeightObjective.LOSE_WEIGHT && bmi != null && bmi.compareTo(LEAN_BMI) < 0) {
            throw ApiException.badRequest("GOAL_NOT_SUITABLE",
                    "Your weight is already on the low side for your height, so a weight loss goal is not suitable.");
        }
        if (objective == WeightObjective.GAIN_WEIGHT && bmi != null && bmi.compareTo(OBESE_BMI) >= 0) {
            throw ApiException.badRequest("GOAL_NOT_SUITABLE",
                    "A weight gain goal is not suitable at your current weight. "
                            + "Maintaining your weight while building strength may suit you better.");
        }
        if (targetKg != null && (objective == WeightObjective.LOSE_WEIGHT || objective == WeightObjective.GAIN_WEIGHT)) {
            String impossible = BodyChecks.impossibleWeight(targetKg);
            if (impossible != null) {
                throw ApiException.invalidField("targetWeight", impossible);
            }
            if (currentKg != null) {
                boolean wrongWay = objective == WeightObjective.LOSE_WEIGHT
                        ? targetKg.compareTo(currentKg) >= 0 : targetKg.compareTo(currentKg) <= 0;
                if (wrongWay) {
                    throw ApiException.invalidField("targetWeight", objective == WeightObjective.LOSE_WEIGHT
                            ? "Your target weight must be below your current weight."
                            : "Your target weight must be above your current weight.");
                }
            }
            if (objective == WeightObjective.LOSE_WEIGHT && heightCm != null
                    && BodyChecks.bmi(targetKg, heightCm).compareTo(LEAN_BMI) < 0) {
                throw ApiException.invalidField("targetWeight",
                        "That target is too low for your height. Please choose a higher target weight.");
            }
        }
        if (rateKg != null) {
            BigDecimal max = objective == WeightObjective.GAIN_WEIGHT ? new BigDecimal("0.5") : BigDecimal.ONE;
            if (rateKg.compareTo(new BigDecimal("0.1")) < 0 || rateKg.compareTo(max) > 0) {
                throw ApiException.invalidField("weeklyRateKg",
                        "Choose a pace between 0.1 and " + max.stripTrailingZeros().toPlainString() + " kg per week.");
            }
        }
    }
}