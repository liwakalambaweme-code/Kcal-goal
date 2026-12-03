package com.kcalgoal.workout;

import com.kcalgoal.common.ApiException;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Checks on the numbers typed into a set. Impossible = 400, unusual = "are you sure?" (409). */
final class SetRules {

    static final BigDecimal MAX_KG = new BigDecimal("500");
    static final BigDecimal ASK_ABOVE_KG = new BigDecimal("300");
    static final int MAX_REPS = 100;
    static final int ASK_ABOVE_REPS = 50;

    private SetRules() {}

    static BigDecimal weight(BigDecimal weightKg, boolean confirm) {
        BigDecimal w = weightKg.setScale(2, RoundingMode.HALF_UP);
        if (w.signum() < 0 || w.compareTo(MAX_KG) > 0) {
            throw ApiException.invalidField("weightKg", "Choose a weight between 0 and 500 kg.");
        }
        if (!confirm && w.compareTo(ASK_ABOVE_KG) > 0) {
            throw ApiException.confirmationRequired("weightKg",
                    w.stripTrailingZeros().toPlainString() + " kg is very heavy. Are you sure?");
        }
        return w;
    }

    static int reps(Integer reps, boolean confirm) {
        if (reps == null || reps < 1 || reps > MAX_REPS) {
            throw ApiException.invalidField("reps", "Choose between 1 and 100 repetitions.");
        }
        if (!confirm && reps > ASK_ABOVE_REPS) {
            throw ApiException.confirmationRequired("reps", reps + " repetitions in one set is a lot. Are you sure?");
        }
        return reps;
    }
}
