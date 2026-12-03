package com.kcalgoal.coach;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.kcalgoal.goal.MuscleGroup;
import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.List;
import org.junit.jupiter.api.Test;

class CoachRulesTest {

    private static BigDecimal d(String v) { return new BigDecimal(v); }

    @Test
    void twelveRepsOnEverySetMeansAddWeight() {
        var s = CoachRules.next(d("80"), List.of(12, 12, 13));
        assertEquals(0, d("82.5").compareTo(s.weightKg()));
        assertEquals(8, s.reps());
        assertTrue(s.message().contains("82.5"));
    }

    @Test
    void otherwiseKeepTheWeightAndAddOneRep() {
        var s = CoachRules.next(d("80"), List.of(10, 9, 8));
        assertEquals(0, d("80").compareTo(s.weightKg()));
        assertEquals(9, s.reps());
    }

    @Test
    void theRepTargetStopsAtTwelve() {
        var s = CoachRules.next(d("50"), List.of(12, 11));
        assertEquals(0, d("50").compareTo(s.weightKg()));
        assertEquals(12, s.reps());
    }

    @Test
    void bodyweightSetsAskForOneMoreRep() {
        var s = CoachRules.next(BigDecimal.ZERO, List.of(10, 8));
        assertEquals(0, BigDecimal.ZERO.compareTo(s.weightKg()));
        assertEquals(9, s.reps());
    }

    @Test
    void untrainedGroupsAreTheOnesMissing() {
        var missing = CoachRules.untrained(EnumSet.of(MuscleGroup.CHEST, MuscleGroup.BACK));
        assertEquals(7, missing.size());
        assertFalse(missing.contains(MuscleGroup.CHEST));
        assertTrue(missing.contains(MuscleGroup.CALVES));
    }

    @Test
    void balanceMessagesReadWell() {
        assertTrue(CoachRules.balanceMessage(0, List.of(MuscleGroup.CHEST), 14).startsWith("No workouts"));
        assertTrue(CoachRules.balanceMessage(2, List.of(MuscleGroup.CALVES), 14).contains("calves"));
        assertTrue(CoachRules.balanceMessage(9, List.of(), 14).contains("balanced"));
    }
}
