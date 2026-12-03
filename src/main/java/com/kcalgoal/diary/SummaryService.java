package com.kcalgoal.diary;

import com.kcalgoal.profile.UserClock;
import com.kcalgoal.target.NutritionTargets;
import com.kcalgoal.target.TargetService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The home-screen numbers for one day: eaten so far, what is left, and water. */
@Service
public class SummaryService {

    static final int DEFAULT_WATER_TARGET_ML = 2000;

    private final DiaryService diary;
    private final WaterService water;
    private final TargetService targets;
    private final UserClock clock;

    public SummaryService(DiaryService diary, WaterService water, TargetService targets, UserClock clock) {
        this.diary = diary;
        this.water = water;
        this.targets = targets;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public DiaryDtos.SummaryResponse summary(UUID userId, LocalDate date) {
        LocalDate day = date == null ? clock.today(userId) : date;
        DiaryDtos.DayResponse eaten = diary.day(userId, day);
        int waterMl = water.day(userId, day).totalMl();
        TargetService.Result r = targets.targetsFor(userId);
        NutritionTargets t = r.targets();

        DiaryDtos.Totals remaining = null;
        Integer percent = null;
        int waterTarget = DEFAULT_WATER_TARGET_ML;
        boolean waterDefault = true;
        if (t != null) {
            var goal = new DiaryDtos.Totals(new BigDecimal(t.kcal()), new BigDecimal(t.proteinG()),
                    new BigDecimal(t.carbsG()), new BigDecimal(t.fatG()));
            remaining = NutrientMath.minus(goal, eaten.totals());
            if (t.kcal() > 0) {
                percent = (int) Math.round(eaten.totals().kcal().doubleValue() * 100.0 / t.kcal());
            }
            waterTarget = t.waterMl();
            waterDefault = false;
        }
        int waterPercent = (int) Math.min(100, Math.round(waterMl * 100.0 / waterTarget));
        return new DiaryDtos.SummaryResponse(day, eaten.totals(), t == null ? "INCOMPLETE" : "READY", r.missing(), t,
                remaining, percent, new DiaryDtos.WaterProgress(waterMl, waterTarget, waterDefault, waterPercent),
                eaten.entries().size());
    }
}