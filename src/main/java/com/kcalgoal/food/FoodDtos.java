package com.kcalgoal.food;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public final class FoodDtos {

    private FoodDtos() {}

    public record CreateFoodRequest(
            @NotBlank(message = "Enter a name.") @Size(max = 120, message = "Keep the name under 120 characters.") String name,
            @Size(max = 80, message = "Keep the brand under 80 characters.") String brand,
            FoodKind kind,
            @NotBlank(message = "Say what one serving is, for example '1 scoop'.")
            @Size(max = 60, message = "Keep the serving description under 60 characters.") String servingLabel,
            @DecimalMin(value = "0.1", message = "Enter the serving weight in grams.") BigDecimal servingGrams,
            @NotNull(message = "Enter the calories.") @DecimalMin(value = "0", message = "Calories cannot be negative.") BigDecimal kcal,
            @NotNull(message = "Enter the protein.") @DecimalMin(value = "0", message = "Protein cannot be negative.") BigDecimal proteinG,
            @NotNull(message = "Enter the carbohydrates.") @DecimalMin(value = "0", message = "Carbohydrates cannot be negative.") BigDecimal carbsG,
            @NotNull(message = "Enter the fat.") @DecimalMin(value = "0", message = "Fat cannot be negative.") BigDecimal fatG,
            Boolean confirmUnusual) {}

    public record FoodView(String id, String name, String brand, FoodKind kind, String servingLabel,
                           BigDecimal servingGrams, BigDecimal kcal, BigDecimal proteinG, BigDecimal carbsG,
                           BigDecimal fatG, boolean custom) {
        public static FoodView of(Food f) {
            return new FoodView(f.getId().toString(), f.getName(), f.getBrand(), f.getKind(), f.getServingLabel(),
                    f.getServingGrams(), f.getKcal(), f.getProteinG(), f.getCarbsG(), f.getFatG(), f.isCustom());
        }
    }
}