package com.kcalgoal.diary;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Rounding rules for diary totals: every entry total is rounded to 1 decimal, day totals add those up. */
public final class NutrientMath {

    private NutrientMath() {}

    public static BigDecimal times(BigDecimal perServing, BigDecimal servings) {
        return perServing.multiply(servings).setScale(1, RoundingMode.HALF_UP);
    }

    public static DiaryDtos.Totals zero() {
        BigDecimal z = new BigDecimal("0.0");
        return new DiaryDtos.Totals(z, z, z, z);
    }

    public static DiaryDtos.Totals add(DiaryDtos.Totals a, DiaryDtos.Totals b) {
        return new DiaryDtos.Totals(a.kcal().add(b.kcal()), a.proteinG().add(b.proteinG()),
                a.carbsG().add(b.carbsG()), a.fatG().add(b.fatG()));
    }

    public static DiaryDtos.Totals sum(List<DiaryDtos.Totals> list) {
        DiaryDtos.Totals t = zero();
        for (DiaryDtos.Totals x : list) {
            t = add(t, x);
        }
        return t;
    }

    public static DiaryDtos.Totals minus(DiaryDtos.Totals a, DiaryDtos.Totals b) {
        return new DiaryDtos.Totals(a.kcal().subtract(b.kcal()), a.proteinG().subtract(b.proteinG()),
                a.carbsG().subtract(b.carbsG()), a.fatG().subtract(b.fatG()));
    }
}