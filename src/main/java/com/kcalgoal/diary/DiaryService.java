package com.kcalgoal.diary;

import com.kcalgoal.common.ApiException;
import com.kcalgoal.food.Food;
import com.kcalgoal.food.FoodDtos;
import com.kcalgoal.food.FoodRepository;
import com.kcalgoal.profile.UserClock;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DiaryService {

    private static final BigDecimal MIN_SERVINGS = new BigDecimal("0.1");
    private static final BigDecimal MAX_SERVINGS = new BigDecimal("100");
    private static final BigDecimal ASK_ABOVE = new BigDecimal("10");
    private static final LocalDate EARLIEST = LocalDate.of(2020, 1, 1);

    private final DiaryEntryRepository entries;
    private final FoodRepository foods;
    private final UserClock clock;

    public DiaryService(DiaryEntryRepository entries, FoodRepository foods, UserClock clock) {
        this.entries = entries;
        this.foods = foods;
        this.clock = clock;
    }

    @Transactional
    public DiaryDtos.EntryView add(UUID userId, UUID foodId, MealType meal, BigDecimal servings, LocalDate date, boolean confirm) {
        LocalDate today = clock.today(userId);
        LocalDate day = date == null ? today : date;
        checkDate(day, today);
        BigDecimal amount = checkServings(servings, confirm);
        Food food = foods.findVisible(foodId, userId)
                .orElseThrow(() -> ApiException.notFound("FOOD_NOT_FOUND", "That food was not found."));
        return view(entries.save(new DiaryEntry(userId, day, meal, food, amount)));
    }

    @Transactional
    public DiaryDtos.EntryView update(UUID userId, UUID entryId, MealType meal, BigDecimal servings, boolean confirm) {
        DiaryEntry e = owned(userId, entryId);
        BigDecimal amount = servings == null ? null : checkServings(servings, confirm);
        e.change(meal, amount);
        return view(entries.save(e));
    }

    @Transactional
    public void delete(UUID userId, UUID entryId) {
        entries.delete(owned(userId, entryId));
    }

    @Transactional(readOnly = true)
    public DiaryDtos.DayResponse day(UUID userId, LocalDate date) {
        LocalDate day = date == null ? clock.today(userId) : date;
        List<DiaryDtos.EntryView> views = entries.forDay(userId, day).stream().map(DiaryService::view).toList();
        List<DiaryDtos.MealSection> sections = new ArrayList<>();
        for (MealType meal : MealType.values()) {
            List<DiaryDtos.EntryView> inMeal = views.stream().filter(v -> v.meal() == meal).toList();
            sections.add(new DiaryDtos.MealSection(meal, inMeal.size(),
                    NutrientMath.sum(inMeal.stream().map(DiaryDtos.EntryView::total).toList())));
        }
        return new DiaryDtos.DayResponse(day, views, sections,
                NutrientMath.sum(views.stream().map(DiaryDtos.EntryView::total).toList()));
    }

    /** Foods this person logged most recently (each once, newest first), for quick re-logging. */
    @Transactional(readOnly = true)
    public List<FoodDtos.FoodView> recentFoods(UUID userId) {
        Set<UUID> ids = new LinkedHashSet<>();
        for (DiaryEntry e : entries.recent(userId, PageRequest.of(0, 60))) {
            if (e.getFoodId() != null) {
                ids.add(e.getFoodId());
            }
            if (ids.size() >= 15) {
                break;
            }
        }
        if (ids.isEmpty()) {
            return List.of();
        }
        Map<UUID, Food> byId = foods.findVisibleByIds(ids, userId).stream()
                .collect(Collectors.toMap(Food::getId, Function.identity()));
        return ids.stream().filter(byId::containsKey).map(id -> FoodDtos.FoodView.of(byId.get(id))).toList();
    }

    private DiaryEntry owned(UUID userId, UUID entryId) {
        return entries.findOwned(entryId, userId)
                .orElseThrow(() -> ApiException.notFound("ENTRY_NOT_FOUND", "That diary entry was not found."));
    }

    private static void checkDate(LocalDate day, LocalDate today) {
        if (day.isAfter(today)) {
            throw ApiException.invalidField("date", "The date cannot be in the future.");
        }
        if (day.isBefore(EARLIEST)) {
            throw ApiException.invalidField("date", "That date is too far in the past.");
        }
    }

    private static BigDecimal checkServings(BigDecimal servings, boolean confirm) {
        BigDecimal amount = servings.setScale(2, RoundingMode.HALF_UP);
        if (amount.compareTo(MIN_SERVINGS) < 0 || amount.compareTo(MAX_SERVINGS) > 0) {
            throw ApiException.invalidField("servings", "Choose between 0.1 and 100 servings.");
        }
        if (!confirm && amount.compareTo(ASK_ABOVE) > 0) {
            throw ApiException.confirmationRequired("servings",
                    amount.stripTrailingZeros().toPlainString() + " servings is a lot. Are you sure?");
        }
        return amount;
    }

    static DiaryDtos.EntryView view(DiaryEntry e) {
        var per = new DiaryDtos.Totals(e.getKcal(), e.getProteinG(), e.getCarbsG(), e.getFatG());
        var total = new DiaryDtos.Totals(NutrientMath.times(e.getKcal(), e.getServings()),
                NutrientMath.times(e.getProteinG(), e.getServings()),
                NutrientMath.times(e.getCarbsG(), e.getServings()),
                NutrientMath.times(e.getFatG(), e.getServings()));
        return new DiaryDtos.EntryView(e.getId().toString(), e.getEntryDate(), e.getMeal(),
                e.getFoodId() == null ? null : e.getFoodId().toString(), e.getFoodName(), e.getBrand(), e.getKind(),
                e.getServingLabel(), e.getServings(), per, total);
    }
}