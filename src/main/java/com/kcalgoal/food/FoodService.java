package com.kcalgoal.food;

import com.kcalgoal.common.ApiException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FoodService {

    static final int MAX_CUSTOM_FOODS = 500;
    private static final int RESULT_LIMIT = 30;

    private final FoodRepository foods;

    public FoodService(FoodRepository foods) {
        this.foods = foods;
    }

    /** Search by name or brand. Names that start with the text come first. Empty text lists the first foods. */
    @Transactional(readOnly = true)
    public List<Food> search(UUID userId, String text, FoodKind kind) {
        String clean = text == null ? "" : text.trim().toLowerCase().replace("%", "").replace("_", "");
        String pattern = "%" + clean + "%";
        var page = PageRequest.of(0, 100);
        List<Food> found = kind == null ? foods.search(userId, pattern, page) : foods.searchKind(userId, pattern, kind, page);
        return found.stream()
                .sorted(Comparator.comparing((Food f) -> !f.getName().toLowerCase().startsWith(clean))
                        .thenComparing(f -> f.getName().toLowerCase()))
                .limit(RESULT_LIMIT)
                .toList();
    }

    @Transactional(readOnly = true)
    public Food get(UUID userId, UUID foodId) {
        return foods.findVisible(foodId, userId)
                .orElseThrow(() -> ApiException.notFound("FOOD_NOT_FOUND", "That food was not found."));
    }

    @Transactional(readOnly = true)
    public List<Food> mine(UUID userId) {
        return foods.mine(userId);
    }

    @Transactional
    public Food create(UUID userId, FoodDtos.CreateFoodRequest r) {
        if (foods.countByOwnerUserId(userId) >= MAX_CUSTOM_FOODS) {
            throw ApiException.conflict("CUSTOM_FOOD_LIMIT", "You have reached the limit of " + MAX_CUSTOM_FOODS + " custom foods.");
        }
        BigDecimal kcal = one(r.kcal());
        BigDecimal protein = one(r.proteinG());
        BigDecimal carbs = one(r.carbsG());
        BigDecimal fat = one(r.fatG());
        BigDecimal grams = r.servingGrams() == null ? null : one(r.servingGrams());
        String impossible = FoodRules.impossible(kcal, protein, carbs, fat, grams);
        if (impossible != null) {
            throw ApiException.invalidField("kcal", impossible);
        }
        if (!Boolean.TRUE.equals(r.confirmUnusual())) {
            String warning = FoodRules.unusual(kcal, protein, carbs, fat);
            if (warning != null) {
                throw ApiException.confirmationRequired("kcal", warning);
            }
        }
        String brand = r.brand() == null || r.brand().isBlank() ? null : r.brand().trim();
        FoodKind kind = r.kind() == null ? FoodKind.FOOD : r.kind();
        return foods.save(new Food(userId, r.name().trim(), brand, kind, r.servingLabel().trim(), grams,
                kcal, protein, carbs, fat));
    }

    @Transactional
    public void delete(UUID userId, UUID foodId) {
        Food f = foods.findVisible(foodId, userId)
                .orElseThrow(() -> ApiException.notFound("FOOD_NOT_FOUND", "That food was not found."));
        if (!f.isCustom()) {
            throw ApiException.forbidden("CATALOGUE_FOOD", "Built-in foods cannot be deleted.");
        }
        foods.delete(f);
    }

    private static BigDecimal one(BigDecimal v) {
        return v.setScale(1, RoundingMode.HALF_UP);
    }
}