package com.kcalgoal.target;

import java.util.List;

/** Daily goals worked out from the profile. kcal, protein, carbs and fat are per day; water is in ml. */
public record NutritionTargets(int kcal, int proteinG, int carbsG, int fatG, int waterMl,
                               int bmr, int tdee, boolean manual, boolean restricted, List<String> notes) {
}