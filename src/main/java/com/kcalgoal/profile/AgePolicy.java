package com.kcalgoal.profile;

import java.time.LocalDate;
import java.time.Period;

public final class AgePolicy {

    public static final int MINIMUM_AGE = 13;
    public static final int ADULT_AGE = 18;
    public static final int MAXIMUM_AGE = 120;

    private AgePolicy() {}

    public static int ageOn(LocalDate dateOfBirth, LocalDate today) {
        return Period.between(dateOfBirth, today).getYears();
    }

    public static AgeBand bandFor(int age) {
        if (age < MINIMUM_AGE) {
            return AgeBand.UNDER_13;
        }
        return age < ADULT_AGE ? AgeBand.TEEN : AgeBand.ADULT;
    }
}