package com.kcalgoal.social;

import com.kcalgoal.auth.LoginDtos.LoginResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class SocialController {

    private final SocialLoginService service;

    public SocialController(SocialLoginService service) {
        this.service = service;
    }

    /** Sign in (or sign up) with a Google or Apple ID token obtained by the iPhone app. */
    @PostMapping("/social")
    public LoginResponse login(@Valid @RequestBody SocialDtos.SocialLoginRequest req) {
        return service.login(req);
    }
}
