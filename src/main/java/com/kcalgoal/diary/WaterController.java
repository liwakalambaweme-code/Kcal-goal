package com.kcalgoal.diary;

import com.kcalgoal.common.CurrentUser;
import com.kcalgoal.session.SessionUser;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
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
@RequestMapping("/api/v1/water")
public class WaterController {

    private final WaterService service;

    public WaterController(WaterService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DiaryDtos.WaterView add(@CurrentUser SessionUser user, @Valid @RequestBody DiaryDtos.AddWaterRequest req) {
        return service.add(user.userId(), req.ml(), req.date(), Boolean.TRUE.equals(req.confirmUnusual()));
    }

    @GetMapping
    public DiaryDtos.WaterDay day(@CurrentUser SessionUser user,
                                  @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.day(user.userId(), date);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUser SessionUser user, @PathVariable UUID id) {
        service.delete(user.userId(), id);
    }
}