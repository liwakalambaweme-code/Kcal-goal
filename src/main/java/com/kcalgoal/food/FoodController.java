package com.kcalgoal.food;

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
@RequestMapping("/api/v1/foods")
public class FoodController {

    private final FoodService service;

    public FoodController(FoodService service) {
        this.service = service;
    }

    /** ?q=text (name or brand) and ?kind=FOOD or SUPPLEMENT. At most 30 results. */
    @GetMapping
    public List<FoodDtos.FoodView> search(@CurrentUser SessionUser user,
                                          @RequestParam(required = false) String q,
                                          @RequestParam(required = false) FoodKind kind) {
        return service.search(user.userId(), q, kind).stream().map(FoodDtos.FoodView::of).toList();
    }

    @GetMapping("/mine")
    public List<FoodDtos.FoodView> mine(@CurrentUser SessionUser user) {
        return service.mine(user.userId()).stream().map(FoodDtos.FoodView::of).toList();
    }

    @GetMapping("/{id}")
    public FoodDtos.FoodView get(@CurrentUser SessionUser user, @PathVariable UUID id) {
        return FoodDtos.FoodView.of(service.get(user.userId(), id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FoodDtos.FoodView create(@CurrentUser SessionUser user, @Valid @RequestBody FoodDtos.CreateFoodRequest req) {
        return FoodDtos.FoodView.of(service.create(user.userId(), req));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUser SessionUser user, @PathVariable UUID id) {
        service.delete(user.userId(), id);
    }
}