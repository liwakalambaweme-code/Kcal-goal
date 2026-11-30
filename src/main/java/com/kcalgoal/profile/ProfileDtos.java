package com.kcalgoal.profile;

import com.kcalgoal.weight.WeightDtos;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class ProfileDtos {

    private ProfileDtos() {}

    public enum HeightInputUnit { CM, IN, FT }

    /** Either value + unit (cm, in or decimal ft), or feet (+ optional inches). */
    public record HeightInput(
            @DecimalMin(value = "0.01", message = "Enter a height.") BigDecimal value,
            HeightInputUnit unit,
            @Min(value = 0, message = "Enter feet.") @Max(value = 20, message = "Check the feet.") Integer feet,
            @DecimalMin(value = "0", message = "Enter inches.") BigDecimal inches) {

        public BigDecimal toCm() {
            if (feet != null) {
                return Measurements.feetAndInchesToCm(feet, inches == null ? BigDecimal.ZERO : inches);
            }
            if (value == null || unit == null) {
                return null;
            }
            return switch (unit) {
                case CM -> value.setScale(1, java.math.RoundingMode.HALF_UP);
                case IN -> Measurements.inchesToCm(value);
                case FT -> Measurements.feetToCm(value);
            };
        }
    }

    /** Every field is optional: only the ones you send are changed. */
    public record UpdateProfileRequest(
            LocalDate dateOfBirth,
            @Min(value = 0, message = "Enter a valid age.") @Max(value = 130, message = "Enter a valid age.") Integer age,
            Sex sex,
            @Valid HeightInput height,
            @Valid WeightDtos.WeightInput weight,
            ActivityLevel activityLevel,
            TrainingLevel trainingLevel,
            HeightUnit heightUnit,
            WeightUnit weightUnit,
            String timeZone,
            OnboardingStatus onboardingStatus,
            Boolean confirmUnusual) {}

    public record HeightView(BigDecimal cm, BigDecimal inches, int feet, BigDecimal inchesRemainder) {}

    public record WeightView(BigDecimal kg, BigDecimal lb, LocalDate date) {}

    public record ProfileResponse(
            String username, String email, boolean emailVerified,
            LocalDate dateOfBirth, Integer age, AgeBand ageBand, boolean dobIsEstimate,
            Sex sex, HeightView height, WeightView weight,
            ActivityLevel activityLevel, TrainingLevel trainingLevel,
            HeightUnit heightUnit, WeightUnit weightUnit, String timeZone,
            OnboardingStatus onboardingStatus, List<String> missingForTargets, boolean readyForTargets) {}
}