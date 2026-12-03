package com.kcalgoal.exercise;

import com.kcalgoal.common.CurrentUser;
import com.kcalgoal.goal.MuscleGroup;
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
@RequestMapping("/api/v1/exercises")
public class ExerciseController {

    private final ExerciseService service;

    public ExerciseController(ExerciseService service) {
        this.service = service;
    }

    /** ?muscleGroup=CHEST and/or ?q=text. */
    @GetMapping
    public List<ExerciseDtos.ExerciseView> list(@CurrentUser SessionUser user,
                                                @RequestParam(required = false) MuscleGroup muscleGroup,
                                                @RequestParam(required = false) String q) {
        return service.list(user.userId(), muscleGroup, q).stream().map(ExerciseDtos.ExerciseView::of).toList();
    }

    @GetMapping("/groups")
    public List<ExerciseDtos.GroupCount> groups(@CurrentUser SessionUser user) {
        return service.groups(user.userId());
    }

    @GetMapping("/{id}")
    public ExerciseDtos.ExerciseView get(@CurrentUser SessionUser user, @PathVariable UUID id) {
        return ExerciseDtos.ExerciseView.of(service.get(user.userId(), id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExerciseDtos.ExerciseView create(@CurrentUser SessionUser user,
                                            @Valid @RequestBody ExerciseDtos.CreateExerciseRequest req) {
        return ExerciseDtos.ExerciseView.of(service.create(user.userId(), req));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUser SessionUser user, @PathVariable UUID id) {
        service.delete(user.userId(), id);
    }
}
