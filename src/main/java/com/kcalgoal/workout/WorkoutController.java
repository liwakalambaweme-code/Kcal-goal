package com.kcalgoal.workout;

import com.kcalgoal.common.CurrentUser;
import com.kcalgoal.session.SessionUser;
import jakarta.validation.Valid;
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
@RequestMapping("/api/v1/workouts")
public class WorkoutController {

    private final WorkoutService service;
    private final ProgressService progress;

    public WorkoutController(WorkoutService service, ProgressService progress) {
        this.service = service;
        this.progress = progress;
    }

    /** Type in a workout you already did. */
    @PostMapping("/manual")
    @ResponseStatus(HttpStatus.CREATED)
    public WorkoutDtos.WorkoutView manual(@CurrentUser SessionUser user,
                                          @Valid @RequestBody WorkoutDtos.ManualWorkoutRequest req) {
        return service.manual(user.userId(), req);
    }

    /** Start a live workout (the timer begins). The body is optional: {"title":"Leg day"}. */
    @PostMapping("/live")
    @ResponseStatus(HttpStatus.CREATED)
    public WorkoutDtos.WorkoutView start(@CurrentUser SessionUser user,
                                         @Valid @RequestBody(required = false) WorkoutDtos.StartWorkoutRequest req) {
        return service.start(user.userId(), req == null ? null : req.title());
    }

    /** The workout in progress (404 NO_ACTIVE_WORKOUT when there is none). */
    @GetMapping("/active")
    public WorkoutDtos.WorkoutView active(@CurrentUser SessionUser user) {
        return service.active(user.userId());
    }

    /** Finished workouts, newest first. ?limit=20 (1 to 100). */
    @GetMapping
    public List<WorkoutDtos.WorkoutListItem> history(@CurrentUser SessionUser user,
                                                     @RequestParam(required = false) Integer limit) {
        return service.history(user.userId(), limit);
    }

    /** Totals for the last N days. ?days=30 (7 to 365). */
    @GetMapping("/stats")
    public WorkoutDtos.StatsResponse stats(@CurrentUser SessionUser user, @RequestParam(required = false) Integer days) {
        return progress.stats(user.userId(), days);
    }

    @GetMapping("/{id}")
    public WorkoutDtos.WorkoutView get(@CurrentUser SessionUser user, @PathVariable UUID id) {
        return service.get(user.userId(), id);
    }

    @PostMapping("/{id}/pause")
    public WorkoutDtos.WorkoutView pause(@CurrentUser SessionUser user, @PathVariable UUID id) {
        return service.pause(user.userId(), id);
    }

    @PostMapping("/{id}/resume")
    public WorkoutDtos.WorkoutView resume(@CurrentUser SessionUser user, @PathVariable UUID id) {
        return service.resume(user.userId(), id);
    }

    @PostMapping("/{id}/finish")
    public WorkoutDtos.WorkoutView finish(@CurrentUser SessionUser user, @PathVariable UUID id) {
        return service.finish(user.userId(), id);
    }

    @PostMapping("/{id}/sets")
    @ResponseStatus(HttpStatus.CREATED)
    public WorkoutDtos.AddSetResponse addSet(@CurrentUser SessionUser user, @PathVariable UUID id,
                                             @Valid @RequestBody WorkoutDtos.AddSetRequest req) {
        return service.addSet(user.userId(), id, req);
    }

    @DeleteMapping("/{id}/sets/{setId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSet(@CurrentUser SessionUser user, @PathVariable UUID id, @PathVariable UUID setId) {
        service.deleteSet(user.userId(), id, setId);
    }

    /** Discard a workout (works for unfinished and finished ones). */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUser SessionUser user, @PathVariable UUID id) {
        service.delete(user.userId(), id);
    }
}
