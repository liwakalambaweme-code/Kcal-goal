package com.kcalgoal.goal;

import com.kcalgoal.common.CurrentUser;
import com.kcalgoal.session.SessionUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/goals")
public class GoalController {

    private final GoalService service;

    public GoalController(GoalService service) {
        this.service = service;
    }

    @PutMapping("/current")
    public GoalDtos.GoalView set(@CurrentUser SessionUser user, @Valid @RequestBody GoalDtos.GoalRequest req) {
        Goal g = service.setGoal(user.userId(), req.weightObjective(), Boolean.TRUE.equals(req.buildMuscle()),
                GoalService.focusOf(req.muscleFocus()),
                req.targetWeight() == null ? null : req.targetWeight().toKg(), req.weeklyRateKg());
        return GoalDtos.GoalView.of(g);
    }

    @GetMapping("/current")
    public GoalDtos.CurrentGoalResponse current(@CurrentUser SessionUser user) {
        return service.current(user.userId())
                .map(g -> new GoalDtos.CurrentGoalResponse(true, GoalDtos.GoalView.of(g)))
                .orElse(new GoalDtos.CurrentGoalResponse(false, null));
    }

    @DeleteMapping("/current")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@CurrentUser SessionUser user) {
        service.cancel(user.userId());
    }

    @GetMapping("/history")
    public List<GoalDtos.GoalView> history(@CurrentUser SessionUser user) {
        return service.history(user.userId()).stream().map(GoalDtos.GoalView::of).toList();
    }
}