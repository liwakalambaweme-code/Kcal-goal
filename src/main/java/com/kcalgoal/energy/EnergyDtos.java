package com.kcalgoal.energy;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class EnergyDtos {

    private EnergyDtos() {}

    /**
     * totalBurnedKcal = restingKcal + walkingKcal + workoutKcal. balanceKcal = consumedKcal - totalBurnedKcal
     * (negative means more burned than eaten). All values are estimates for the whole day.
     */
    public record EnergyResponse(LocalDate date, int restingKcal, int walkingKcal, int workoutKcal,
                                 int totalBurnedKcal, int consumedKcal, int balanceKcal, int steps,
                                 BigDecimal distanceKm, int workoutMinutes, String note) {}
}
