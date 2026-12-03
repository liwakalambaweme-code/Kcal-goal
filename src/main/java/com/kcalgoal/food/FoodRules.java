package com.kcalgoal.food;

import java.math.BigDecimal;

/** Sanity checks for a food typed in by the user (for example from a packet label). */
public final class FoodRules {

    private FoodRules() {}

    /** Message when the numbers cannot be real, otherwise null. servingGrams may be null. */
    public static String impossible(BigDecimal kcal, BigDecimal protein, BigDecimal carbs, BigDecimal fat, BigDecimal servingGrams) {
        if (kcal.compareTo(new BigDecimal("5000")) > 0) {
            return "More than 5000 kcal in one serving is not possible. Please check the number.";
        }
        if (protein.compareTo(new BigDecimal("500")) > 0 || carbs.compareTo(new BigDecimal("500")) > 0
                || fat.compareTo(new BigDecimal("500")) > 0) {
            return "That amount of protein, carbohydrate or fat in one serving is not possible.";
        }
        if (servingGrams != null) {
            BigDecimal total = protein.add(carbs).add(fat);
            if (total.compareTo(servingGrams.multiply(new BigDecimal("1.02"))) > 0) {
                return "The protein, carbohydrate and fat add up to more than the serving weight.";
            }
        }
        return null;
    }

    /** Warning when the numbers are possible but look wrong (calories that do not match the macros), else null. */
    public static String unusual(BigDecimal kcal, BigDecimal protein, BigDecimal carbs, BigDecimal fat) {
        if (kcal.compareTo(new BigDecimal("1500")) > 0) {
            return kcal.stripTrailingZeros().toPlainString() + " kcal in one serving is very high. Are you sure?";
        }
        double stated = kcal.doubleValue();
        double worked = 4 * protein.doubleValue() + 4 * carbs.doubleValue() + 9 * fat.doubleValue();
        double diff = Math.abs(stated - worked);
        if (diff > 75 && diff > 0.35 * Math.max(stated, worked)) {
            return "The calories (" + kcal.stripTrailingZeros().toPlainString() + ") do not match the protein, carbohydrate and fat ("
                    + Math.round(worked) + " kcal). Are you sure?";
        }
        return null;
    }
}