package com.kcalgoal.target;

import com.kcalgoal.common.CurrentUser;
import com.kcalgoal.session.SessionUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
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
@RequestMapping("/api/v1/targets")
public class TargetController {

    public record TargetsResponse(String status, List<String> missing, Integer manualKcalTarget, NutritionTargets targets) {}

    public record ManualCaloriesRequest(@NotNull(message = "Enter a calorie target.") Integer kcal) {}

    private final TargetService service;

    public TargetController(TargetService service) {
        this.service = service;
    }

    @GetMapping
    public TargetsResponse get(@CurrentUser SessionUser user) {
        return toResponse(service.targetsFor(user.userId()));
    }

    @PutMapping("/calories")
    public TargetsResponse setCalories(@CurrentUser SessionUser user, @Valid @RequestBody ManualCaloriesRequest req) {
        service.setManualCalories(user.userId(), req.kcal());
        return toResponse(service.targetsFor(user.userId()));
    }

    @DeleteMapping("/calories")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clearCalories(@CurrentUser SessionUser user) {
        service.clearManualCalories(user.userId());
    }

    private static TargetsResponse toResponse(TargetService.Result r) {
        return new TargetsResponse(r.targets() == null ? "INCOMPLETE" : "READY", r.missing(), r.manualKcalTarget(), r.targets());
    }
}