package com.kcalgoal.recommend;

import com.kcalgoal.diary.MealType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Builds a meal suggestion from foods in the database. Nothing here is hard-coded to particular foods:
 * each food is given a role from its own numbers (how much of its energy is protein, carbohydrate or fat),
 * and a plate is a protein food plus a carbohydrate food plus (when there is room) a light side.
 * Pure functions, so it can be tested without a database.
 */
public final class MealPlanner {

    public enum Style { LOSE, MAINTAIN, GAIN }

    public enum Role { PROTEIN, CARB, SIDE, FAT, MIXED }

    /** A food with its nutrition for ONE serving. */
    public record Candidate(UUID id, String name, String servingLabel, double kcal, double proteinG,
                            double carbsG, double fatG) {}

    /** A food and how many servings of it. */
    public record Pick(Candidate food, Role role, double servings) {
        public double kcal() { return food.kcal() * servings; }
        public double proteinG() { return food.proteinG() * servings; }
        public double carbsG() { return food.carbsG() * servings; }
        public double fatG() { return food.fatG() * servings; }
    }

    /** One part of the plate: the main choice and a few swaps with the same job. */
    public record Slot(Role role, Pick main, List<Pick> alternatives) {}

    static final double SIDE_MAX_KCAL = 70;
    static final double PROTEIN_SHARE = 0.30;
    static final double CARB_SHARE = 0.50;
    static final double FAT_SHARE = 0.50;
    static final double MIN_SERVINGS = 0.5;
    static final double MAX_SERVINGS = 4;
    static final int ALTERNATIVES = 2;

    private MealPlanner() {}

    /** How much of the day's calories a meal gets. */
    public static double shareFor(MealType meal) {
        return switch (meal) {
            case BREAKFAST -> 0.25;
            case LUNCH -> 0.35;
            case DINNER -> 0.30;
            case SNACK -> 0.10;
        };
    }

    public static Role roleOf(Candidate c) {
        if (c.kcal() <= SIDE_MAX_KCAL) {
            return Role.SIDE;
        }
        double protein = 4 * c.proteinG() / c.kcal();
        double carbs = 4 * c.carbsG() / c.kcal();
        double fat = 9 * c.fatG() / c.kcal();
        if (protein >= PROTEIN_SHARE) {
            return Role.PROTEIN;
        }
        if (fat >= FAT_SHARE) {
            return Role.FAT;
        }
        if (carbs >= CARB_SHARE) {
            return Role.CARB;
        }
        return Role.MIXED;
    }

    /** Higher is a better fit for the goal. Only compared between foods with the same job. */
    public static double score(Candidate c, Style style, boolean highProtein) {
        double protein = 4 * c.proteinG() / c.kcal();
        double carbs = 4 * c.carbsG() / c.kcal();
        double fat = 9 * c.fatG() / c.kcal();
        double wp;
        double wc;
        double wf;
        switch (style) {
            case LOSE -> { wp = 1.5; wc = 1.0; wf = 0.5; }
            case GAIN -> { wp = 1.0; wc = 1.0; wf = 0.0; }
            default -> { wp = 1.0; wc = 1.0; wf = 0.1; }
        }
        if (highProtein) {
            wp += 0.5;
        }
        double score = protein * wp + carbs * wc - fat * wf;
        if (style == Style.GAIN) {
            score += c.kcal() / 1000.0;
        } else if (style == Style.LOSE) {
            score -= c.kcal() / 2000.0;
        }
        return score;
    }

    public static List<Slot> plan(MealType meal, double budgetKcal, Style style, boolean highProtein,
                                  List<Candidate> pool, Set<UUID> eatenToday) {
        List<Candidate> usable = pool.stream().filter(c -> c.kcal() > 0).toList();
        if (budgetKcal <= 0 || usable.isEmpty()) {
            return List.of();
        }
        if (meal == MealType.SNACK) {
            List<Candidate> snacks = ranked(usable.stream().filter(c -> roleOf(c) != Role.SIDE).toList(),
                    style, highProtein, eatenToday);
            if (snacks.isEmpty()) {
                return List.of();
            }
            Candidate main = snacks.get(0);
            return List.of(slot(roleOf(main), main, snacks.subList(1, snacks.size()), budgetKcal));
        }

        List<Candidate> proteins = ranked(withRole(usable, Role.PROTEIN, Role.MIXED), style, highProtein, eatenToday);
        List<Candidate> carbs = ranked(withRole(usable, Role.CARB, Role.MIXED), style, highProtein, eatenToday);
        List<Candidate> sides = ranked(withRole(usable, Role.SIDE), style, highProtein, eatenToday);

        List<Slot> slots = new ArrayList<>();
        boolean withSide = !sides.isEmpty() && budgetKcal >= 300;
        double sideShare = withSide ? 0.10 : 0.0;
        double each = (1.0 - sideShare) / 2.0;

        Candidate proteinMain = proteins.isEmpty() ? null : proteins.get(0);
        if (proteinMain != null) {
            slots.add(slot(Role.PROTEIN, proteinMain, proteins.subList(1, proteins.size()), budgetKcal * each));
        }
        final Candidate taken = proteinMain;
        List<Candidate> carbPool = carbs.stream().filter(c -> taken == null || !c.id().equals(taken.id())).toList();
        if (!carbPool.isEmpty()) {
            slots.add(slot(Role.CARB, carbPool.get(0), carbPool.subList(1, carbPool.size()), budgetKcal * each));
        }
        if (withSide) {
            slots.add(slot(Role.SIDE, sides.get(0), sides.subList(1, sides.size()), budgetKcal * sideShare));
        }
        return slots;
    }

    private static List<Candidate> withRole(List<Candidate> all, Role... roles) {
        List<Candidate> out = new ArrayList<>();
        for (Role r : roles) {
            for (Candidate c : all) {
                if (roleOf(c) == r) {
                    out.add(c);
                }
            }
        }
        return out;
    }

    /** Best first. Foods already eaten today go to the back, for variety. Ties are broken by name. */
    private static List<Candidate> ranked(List<Candidate> list, Style style, boolean highProtein, Set<UUID> eaten) {
        Comparator<Candidate> byScore = Comparator.comparingDouble((Candidate c) -> -score(c, style, highProtein))
                .thenComparing(Candidate::name);
        List<Candidate> fresh = new ArrayList<>();
        List<Candidate> repeated = new ArrayList<>();
        for (Candidate c : list) {
            (eaten.contains(c.id()) ? repeated : fresh).add(c);
        }
        fresh.sort(byScore);
        repeated.sort(byScore);
        fresh.addAll(repeated);
        return fresh;
    }

    private static Slot slot(Role role, Candidate main, List<Candidate> others, double kcalShare) {
        List<Pick> alternatives = new ArrayList<>();
        for (Candidate c : others) {
            if (alternatives.size() >= ALTERNATIVES) {
                break;
            }
            alternatives.add(new Pick(c, roleOf(c), servingsFor(c, kcalShare)));
        }
        return new Slot(role, new Pick(main, roleOf(main), servingsFor(main, kcalShare)), alternatives);
    }

    /** Servings that bring the food close to its share of calories, in steps of half a serving. */
    static double servingsFor(Candidate c, double kcalShare) {
        double raw = kcalShare / c.kcal();
        double halves = Math.round(raw * 2) / 2.0;
        return Math.max(MIN_SERVINGS, Math.min(MAX_SERVINGS, halves));
    }
}
