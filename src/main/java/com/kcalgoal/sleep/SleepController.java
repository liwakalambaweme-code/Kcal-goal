package com.kcalgoal.sleep;

import com.kcalgoal.common.CurrentUser;
import com.kcalgoal.session.SessionUser;
import jakarta.validation.Valid;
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
@RequestMapping("/api/v1/sleep")
public class SleepController {

    private final SleepService service;

    public SleepController(SleepService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SleepDtos.SleepView log(@CurrentUser SessionUser user, @Valid @RequestBody SleepDtos.SleepRequest req) {
        return service.log(user.userId(), req);
    }

    /** Body is optional: {"wakeTime":"2026-12-04T05:30:00Z","inferredFromPhonePickup":true}. */
    @PostMapping("/wake")
    public SleepDtos.SleepView wake(@CurrentUser SessionUser user, @RequestBody(required = false) SleepDtos.WakeRequest req) {
        return service.wake(user.userId(), req);
    }

    /** ?days=7 (1 to 90): nights, average, shortest, longest and the entries. */
    @GetMapping
    public SleepDtos.SleepSummary summary(@CurrentUser SessionUser user, @RequestParam(required = false) Integer days) {
        return service.summary(user.userId(), days);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUser SessionUser user, @PathVariable UUID id) {
        service.delete(user.userId(), id);
    }
}
