package com.kcalgoal.recommend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.kcalgoal.diary.MealType;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MealPlannerTest {

    private static MealPlanner.Candidate food(String name, double kcal, double p, double c, double f) {
        return new MealPlanner.Candidate(UUID.nameUUIDFromBytes(name.getBytes()), name, "1 serving", kcal, p, c, f);
    }

    private final MealPlanner.Candidate chicken = food("Chicken", 165, 31, 0, 3.6);
    private final MealPlanner.Candidate egg = food("Egg", 78, 6.3, 0.6, 5.3);
    private final MealPlanner.Candidate nshima = food("Nshima", 280, 6, 60, 1.5);
    private final MealPlanner.Candidate rice = food("Rice", 205, 4.3, 45, 0.4);
    private final MealPlanner.Candidate rape = food("Rape", 35, 3, 4, 1.5);
    private final MealPlanner.Candidate groundnuts = food("Groundnuts", 175, 7.5, 5, 15);
    private final List<MealPlanner.Candidate> pool = List.of(chicken, egg, nshima, rice, rape, groundnuts);

    @Test
    void foodsGetARoleFromTheirOwnNumbers() {
        assertEquals(MealPlanner.Role.PROTEIN, MealPlanner.roleOf(chicken));
        assertEquals(MealPlanner.Role.PROTEIN, MealPlanner.roleOf(egg));
        assertEquals(MealPlanner.Role.CARB, MealPlanner.roleOf(nshima));
        assertEquals(MealPlanner.Role.SIDE, MealPlanner.roleOf(rape));
        assertEquals(MealPlanner.Role.FAT, MealPlanner.roleOf(groundnuts));
    }

    @Test
    void aLunchPlateHasProteinCarbAndASideNearTheBudget() {
        var slots = MealPlanner.plan(MealType.LUNCH, 700, MealPlanner.Style.MAINTAIN, false, pool, Set.of());
        assertEquals(3, slots.size());
        assertEquals(MealPlanner.Role.PROTEIN, slots.get(0).role());
        assertEquals(MealPlanner.Role.CARB, slots.get(1).role());
        assertEquals(MealPlanner.Role.SIDE, slots.get(2).role());
        double total = slots.stream().mapToDouble(s -> s.main().kcal()).sum();
        assertTrue(total > 700 * 0.85 && total < 700 * 1.15, "total was " + total);
        // fat-dominant foods are kept for snacks, not main meals
        assertTrue(slots.stream().noneMatch(s -> s.main().food().equals(groundnuts)));
    }

    @Test
    void servingsComeInHalves() {
        var slots = MealPlanner.plan(MealType.DINNER, 640, MealPlanner.Style.MAINTAIN, false, pool, Set.of());
        for (var s : slots) {
            double doubled = s.main().servings() * 2;
            assertEquals(Math.rint(doubled), doubled, 1e-9);
            assertTrue(s.main().servings() >= 0.5 && s.main().servings() <= 4);
        }
    }

    @Test
    void theGoalChangesTheChoice() {
        var lose = MealPlanner.plan(MealType.LUNCH, 700, MealPlanner.Style.LOSE, false, pool, Set.of());
        var gain = MealPlanner.plan(MealType.LUNCH, 700, MealPlanner.Style.GAIN, false, pool, Set.of());
        // losing weight: the lighter carbohydrate; gaining: the more energy-dense one
        assertEquals("Rice", lose.get(1).main().food().name());
        assertEquals("Nshima", gain.get(1).main().food().name());
    }

    @Test
    void foodsAlreadyEatenTodayGoToTheBack() {
        var slots = MealPlanner.plan(MealType.LUNCH, 700, MealPlanner.Style.MAINTAIN, false, pool, Set.of(chicken.id()));
        assertNotEquals("Chicken", slots.get(0).main().food().name());
        // it is still offered as a swap
        assertTrue(slots.get(0).alternatives().stream().anyMatch(a -> a.food().equals(chicken)));
    }

    @Test
    void everyMainChoiceHasSwaps() {
        var slots = MealPlanner.plan(MealType.LUNCH, 700, MealPlanner.Style.MAINTAIN, false, pool, Set.of());
        assertFalse(slots.get(0).alternatives().isEmpty());
        assertFalse(slots.get(1).alternatives().isEmpty());
    }

    @Test
    void aSnackIsASingleItem() {
        var slots = MealPlanner.plan(MealType.SNACK, 150, MealPlanner.Style.MAINTAIN, false, pool, Set.of());
        assertEquals(1, slots.size());
        assertTrue(slots.get(0).main().kcal() <= 150 * 1.5);
    }

    @Test
    void noBudgetOrNoFoodsGivesNothing() {
        assertTrue(MealPlanner.plan(MealType.LUNCH, 0, MealPlanner.Style.MAINTAIN, false, pool, Set.of()).isEmpty());
        assertTrue(MealPlanner.plan(MealType.LUNCH, 500, MealPlanner.Style.MAINTAIN, false, List.of(), Set.of()).isEmpty());
    }
}
