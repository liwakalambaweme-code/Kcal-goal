package com.kcalgoal.profile;

import com.kcalgoal.common.CurrentUser;
import com.kcalgoal.session.SessionUser;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/profile")
public class ProfileController {

    private final ProfileService service;

    public ProfileController(ProfileService service) {
        this.service = service;
    }

    @GetMapping
    public ProfileDtos.ProfileResponse get(@CurrentUser SessionUser user) {
        return service.get(user);
    }

    @PutMapping
    public ProfileDtos.ProfileResponse update(@CurrentUser SessionUser user,
                                              @Valid @RequestBody ProfileDtos.UpdateProfileRequest req) {
        return service.update(user, req);
    }
}