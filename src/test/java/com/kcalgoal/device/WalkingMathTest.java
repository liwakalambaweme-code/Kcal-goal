package com.kcalgoal.device;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.kcalgoal.energy.EnergyMath;
import org.junit.jupiter.api.Test;

class WalkingMathTest {

    @Test
    void distanceComesFromStrideLength() {
        // stride = 0.415 x 175 cm = 72.6 cm; 10000 steps = 7.26 km
        assertEquals(7.2625, WalkingMath.distanceKm(10_000, 175), 0.001);
        assertEquals(0.0, WalkingMath.distanceKm(0, 175), 1e-9);
        // taller people cover more ground per step
        assertTrue(WalkingMath.distanceKm(1000, 190) > WalkingMath.distanceKm(1000, 160));
    }

    @Test
    void walkingCaloriesAreNetOfResting() {
        // 0.5 kcal per kg per km: 70 kg over 7.2625 km = 254 kcal
        assertEquals(254.2, WalkingMath.netKcal(7.2625, 70), 0.1);
        assertEquals(0.0, WalkingMath.netKcal(0, 70), 1e-9);
    }

    @Test
    void workoutCaloriesUseTheExtraMets() {
        // 4 extra METs x 80 kg x 1 hour = 320 kcal
        assertEquals(320.0, EnergyMath.workoutNetKcal(80, 3600), 0.01);
        assertEquals(160.0, EnergyMath.workoutNetKcal(80, 1800), 0.01);
        assertEquals(0.0, EnergyMath.workoutNetKcal(80, 0), 1e-9);
    }
}
