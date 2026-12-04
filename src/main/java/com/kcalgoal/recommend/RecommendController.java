package com.kcalgoal.recommend;

import com.kcalgoal.common.CurrentUser;
import com.kcalgoal.diary.MealType;
import com.kcalgoal.session.SessionUser;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/recommendations")
public class RecommendController {

    private final RecommendService service;

    public RecommendController(RecommendService service) {
        this.service = service;
    }

    /** ?meal=LUNCH (required) and ?date=2026-12-03 (default today). */
    @GetMapping("/meals")
    public RecommendDtos.MealRecommendation meal(@CurrentUser SessionUser user, @RequestParam MealType meal,
                                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.meal(user.userId(), meal, date);
    }
}
