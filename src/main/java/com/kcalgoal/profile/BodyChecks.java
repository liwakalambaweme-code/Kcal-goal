package com.kcalgoal.profile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Sanity checks for typed-in body measurements.
 * "Hard" problems are impossible values (rejected). "Soft" problems are unusual but possible values:
 * the app asks "are you sure?" and the person may insist (the worry is pounds typed as kilograms).
 */
public final class BodyChecks {

    private static final BigDecimal HARD_MIN_HEIGHT_CM = new BigDecimal("30");
    private static final BigDecimal HARD_MAX_HEIGHT_CM = new BigDecimal("600");
    private static final BigDecimal HARD_MIN_WEIGHT_KG = new BigDecimal("5");
    private static final BigDecimal HARD_MAX_WEIGHT_KG = new BigDecimal("700");

    private BodyChecks() {}

    /** Returns a message when the height is impossible, otherwise null. */
    public static String impossibleHeight(BigDecimal cm) {
        if (cm.compareTo(HARD_MIN_HEIGHT_CM) < 0 || cm.compareTo(HARD_MAX_HEIGHT_CM) > 0) {
            return "That height is not possible. Please check it.";
        }
        return null;
    }

    public static String impossibleWeight(BigDecimal kg) {
        if (kg.compareTo(HARD_MIN_WEIGHT_KG) < 0 || kg.compareTo(HARD_MAX_WEIGHT_KG) > 0) {
            return "That weight is not possible. Please check it.";
        }
        return null;
    }

    /** Soft warning for a height, or null when it looks normal. */
    public static String unusualHeight(BigDecimal cm) {
        if (cm.compareTo(new BigDecimal("120")) < 0 || cm.compareTo(new BigDecimal("220")) > 0) {
            return cm.stripTrailingZeros().toPlainString() + " cm is an unusual height. Are you sure?";
        }
        return null;
    }

    /** Soft warning for a weight (heightCm may be null when unknown), or null when it looks normal. */
    public static String unusualWeight(BigDecimal kg, BigDecimal heightCm) {
        String shown = kg.stripTrailingZeros().toPlainString();
        if (heightCm != null) {
            BigDecimal bmi = bmi(kg, heightCm);
            if (bmi.compareTo(new BigDecimal("14")) < 0 || bmi.compareTo(new BigDecimal("45")) > 0) {
                return shown + " kg is unusual for your height. Did you enter pounds as kilograms? Are you sure?";
            }
            return null;
        }
        if (kg.compareTo(new BigDecimal("30")) <= 0 || kg.compareTo(new BigDecimal("180")) > 0) {
            return shown + " kg is unusual. Did you enter pounds as kilograms? Are you sure?";
        }
        return null;
    }

    /** Soft warning when the weight moved implausibly fast since the previous entry. */
    public static String rapidChange(BigDecimal previousKg, LocalDate previousDate,
                                     BigDecimal newKg, LocalDate newDate) {
        if (previousKg == null || previousDate == null) {
            return null;
        }
        long days = Math.max(1, Math.abs(ChronoUnit.DAYS.between(previousDate, newDate)));
        BigDecimal change = newKg.subtract(previousKg).abs();
        if (days <= 14 && change.compareTo(new BigDecimal("2.5")) >= 0
                && change.divide(new BigDecimal(days), 2, RoundingMode.HALF_UP).compareTo(BigDecimal.ONE) > 0) {
            return "That is " + change.stripTrailingZeros().toPlainString() + " kg in " + days
                    + (days == 1 ? " day" : " days") + ", faster than usual. Are you sure?";
        }
        return null;
    }

    /** Body mass index with one decimal. */
    public static BigDecimal bmi(BigDecimal kg, BigDecimal heightCm) {
        BigDecimal metres = heightCm.divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP);
        return kg.divide(metres.multiply(metres), 1, RoundingMode.HALF_UP);
    }

    /** Collects non-null messages (small helper so callers stay short). */
    public static List<String> messages(String... maybe) {
        List<String> out = new ArrayList<>();
        for (String m : maybe) {
            if (m != null) {
                out.add(m);
            }
        }
        return out;
    }
}