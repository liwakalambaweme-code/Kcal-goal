package com.kcalgoal.achievement;

import com.kcalgoal.common.CurrentUser;
import com.kcalgoal.session.SessionUser;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/achievements")
public class AchievementController {

    public record AchievementView(String type, BigDecimal milestoneKg, BigDecimal weightKg, LocalDate achievedOn) {
        static AchievementView of(Achievement a) {
            return new AchievementView(a.getType().name(), a.getMilestoneKg(), a.getWeightKg(), a.getAchievedOn());
        }
    }

    private final AchievementService service;

    public AchievementController(AchievementService service) {
        this.service = service;
    }

    @GetMapping
    public List<AchievementView> history(@CurrentUser SessionUser user) {
        return service.history(user.userId()).stream().map(AchievementView::of).toList();
    }
}