package com.kcalgoal.diary;

import com.kcalgoal.common.CurrentUser;
import com.kcalgoal.food.FoodDtos;
import com.kcalgoal.session.SessionUser;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/diary")
public class DiaryController {

    private final DiaryService diary;
    private final SummaryService summary;

    public DiaryController(DiaryService diary, SummaryService summary) {
        this.diary = diary;
        this.summary = summary;
    }

    /** ?date=2026-12-01 (default: today for the person's time zone). */
    @GetMapping
    public DiaryDtos.DayResponse day(@CurrentUser SessionUser user,
                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return diary.day(user.userId(), date);
    }

    @GetMapping("/summary")
    public DiaryDtos.SummaryResponse summary(@CurrentUser SessionUser user,
                                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return summary.summary(user.userId(), date);
    }

    @GetMapping("/recent-foods")
    public List<FoodDtos.FoodView> recentFoods(@CurrentUser SessionUser user) {
        return diary.recentFoods(user.userId());
    }

    @PostMapping("/entries")
    @ResponseStatus(HttpStatus.CREATED)
    public DiaryDtos.EntryView add(@CurrentUser SessionUser user, @Valid @RequestBody DiaryDtos.AddEntryRequest req) {
        return diary.add(user.userId(), req.foodId(), req.meal(), req.servings(), req.date(),
                Boolean.TRUE.equals(req.confirmUnusual()));
    }

    @PutMapping("/entries/{id}")
    public DiaryDtos.EntryView update(@CurrentUser SessionUser user, @PathVariable UUID id,
                                      @Valid @RequestBody DiaryDtos.UpdateEntryRequest req) {
        return diary.update(user.userId(), id, req.meal(), req.servings(), Boolean.TRUE.equals(req.confirmUnusual()));
    }

    @DeleteMapping("/entries/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUser SessionUser user, @PathVariable UUID id) {
        diary.delete(user.userId(), id);
    }
}