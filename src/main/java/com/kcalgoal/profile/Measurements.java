package com.kcalgoal.profile;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Unit conversions. Everything is stored in cm and kg; these only translate what people type or see. */
public final class Measurements {

    private static final BigDecimal CM_PER_INCH = new BigDecimal("2.54");
    private static final BigDecimal INCHES_PER_FOOT = new BigDecimal("12");
    private static final BigDecimal KG_PER_LB = new BigDecimal("0.45359237");

    private Measurements() {}

    public record FeetInches(int feet, BigDecimal inches) {}

    public static BigDecimal inchesToCm(BigDecimal inches) {
        return inches.multiply(CM_PER_INCH).setScale(1, RoundingMode.HALF_UP);
    }

    public static BigDecimal feetToCm(BigDecimal feet) {
        return inchesToCm(feet.multiply(INCHES_PER_FOOT));
    }

    public static BigDecimal feetAndInchesToCm(int feet, BigDecimal inches) {
        return inchesToCm(new BigDecimal(feet).multiply(INCHES_PER_FOOT).add(inches));
    }

    public static BigDecimal cmToInches(BigDecimal cm) {
        return cm.divide(CM_PER_INCH, 1, RoundingMode.HALF_UP);
    }

    public static FeetInches cmToFeetInches(BigDecimal cm) {
        BigDecimal totalInches = cm.divide(CM_PER_INCH, 1, RoundingMode.HALF_UP);
        int feet = totalInches.divide(INCHES_PER_FOOT, 0, RoundingMode.DOWN).intValue();
        BigDecimal inches = totalInches.subtract(new BigDecimal(feet).multiply(INCHES_PER_FOOT));
        return new FeetInches(feet, inches.setScale(1, RoundingMode.HALF_UP));
    }

    public static BigDecimal lbToKg(BigDecimal lb) {
        return lb.multiply(KG_PER_LB).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal kgToLb(BigDecimal kg) {
        return kg.divide(KG_PER_LB, 1, RoundingMode.HALF_UP);
    }
}