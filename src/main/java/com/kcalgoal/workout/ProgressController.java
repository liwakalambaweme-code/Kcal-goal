package com.kcalgoal.workout;

import com.kcalgoal.common.CurrentUser;
import com.kcalgoal.session.SessionUser;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/progress")
public class ProgressController {

    private final ProgressService progress;

    public ProgressController(ProgressService progress) {
        this.progress = progress;
    }

    /** History, personal bests and trend for one exercise. */
    @GetMapping("/exercises/{exerciseId}")
    public WorkoutDtos.ProgressResponse exercise(@CurrentUser SessionUser user, @PathVariable UUID exerciseId) {
        return progress.exercise(user.userId(), exerciseId);
    }
}
