package com.kcalgoal.coach;

import com.kcalgoal.common.CurrentUser;
import com.kcalgoal.session.SessionUser;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/coach")
public class CoachController {

    private final CoachService service;

    public CoachController(CoachService service) {
        this.service = service;
    }

    /** ?exerciseId=... What to try next time. */
    @GetMapping("/suggestion")
    public CoachDtos.SuggestionResponse suggestion(@CurrentUser SessionUser user, @RequestParam UUID exerciseId) {
        return service.suggestion(user.userId(), exerciseId);
    }

    /** ?days=14 (7 to 90). Which muscle groups were and were not trained. */
    @GetMapping("/balance")
    public CoachDtos.BalanceResponse balance(@CurrentUser SessionUser user, @RequestParam(required = false) Integer days) {
        return service.balance(user.userId(), days);
    }
}
