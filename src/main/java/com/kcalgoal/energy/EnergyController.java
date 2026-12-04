package com.kcalgoal.energy;

import com.kcalgoal.common.CurrentUser;
import com.kcalgoal.session.SessionUser;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/energy")
public class EnergyController {

    private final EnergyService service;

    public EnergyController(EnergyService service) {
        this.service = service;
    }

    /** ?date=2026-12-03 (default today). */
    @GetMapping
    public EnergyDtos.EnergyResponse day(@CurrentUser SessionUser user,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.day(user.userId(), date);
    }
}
