package com.kcalgoal.food;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.kcalgoal.diary.NutrientMath;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class FoodRulesTest {

    private static BigDecimal d(String v) { return new BigDecimal(v); }

    @Test
    void normalFoodPassesBothChecks() {
        // egg: 78 kcal, 6.3 p, 0.6 c, 5.3 f  ->  4*6.3 + 4*0.6 + 9*5.3 = 75.3
        assertNull(FoodRules.impossible(d("78"), d("6.3"), d("0.6"), d("5.3"), d("50")));
        assertNull(FoodRules.unusual(d("78"), d("6.3"), d("0.6"), d("5.3")));
    }

    @Test
    void impossibleNumbersAreCaught() {
        assertNotNull(FoodRules.impossible(d("6000"), d("1"), d("1"), d("1"), null));
        assertNotNull(FoodRules.impossible(d("100"), d("600"), d("1"), d("1"), null));
        // 40 g of nutrients cannot fit in a 30 g serving
        assertNotNull(FoodRules.impossible(d("200"), d("20"), d("10"), d("10"), d("30")));
    }

    @Test
    void mismatchedCaloriesAskForConfirmation() {
        // 500 kcal claimed but the macros only add up to 80
        assertNotNull(FoodRules.unusual(d("500"), d("10"), d("10"), d("0")));
        assertNotNull(FoodRules.unusual(d("1600"), d("100"), d("200"), d("50")));
        // a small mismatch (fibre, rounding) is fine
        assertNull(FoodRules.unusual(d("120"), d("24"), d("3"), d("1.5")));
    }

    @Test
    void entryTotalsAreRoundedToOneDecimal() {
        assertEquals(0, d("156.0").compareTo(NutrientMath.times(d("78"), d("2.00"))));
        assertEquals(0, d("9.5").compareTo(NutrientMath.times(d("6.3"), d("1.50"))));
        assertEquals(1, NutrientMath.times(d("5.3"), d("0.33")).scale());
    }
}