package com.kcalgoal.weight;

import com.kcalgoal.common.ApiException;
import com.kcalgoal.common.CurrentUser;
import com.kcalgoal.session.SessionUser;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/weights")
public class WeightController {

    private final WeightService service;

    public WeightController(WeightService service) {
        this.service = service;
    }

    @PostMapping
    public WeightDtos.RecordWeightResponse record(@CurrentUser SessionUser user,
                                                  @Valid @RequestBody WeightDtos.RecordWeightRequest req) {
        var saved = service.record(user.userId(), req.weight().toKg(), req.date(), req.note(),
                WeightSource.MANUAL, Boolean.TRUE.equals(req.confirmUnusual()));
        return new WeightDtos.RecordWeightResponse(WeightDtos.WeightView.of(saved.entry()),
                saved.newAchievements().stream().map(WeightDtos.AchievementView::of).toList());
    }

    @GetMapping
    public List<WeightDtos.WeightView> list(@CurrentUser SessionUser user,
                                            @RequestParam(required = false) LocalDate from,
                                            @RequestParam(required = false) LocalDate to) {
        return service.range(user.userId(), from, to).stream().map(WeightDtos.WeightView::of).toList();
    }

    @GetMapping("/latest")
    public WeightDtos.WeightView latest(@CurrentUser SessionUser user) {
        return service.latest(user.userId()).map(WeightDtos.WeightView::of)
                .orElseThrow(() -> ApiException.notFound("NO_WEIGHT_ENTRIES", "No weight has been recorded yet."));
    }

    @GetMapping("/progress")
    public WeightDtos.ProgressResponse progress(@CurrentUser SessionUser user) {
        return service.progress(user.userId());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUser SessionUser user, @PathVariable UUID id) {
        service.delete(user.userId(), id);
    }
}