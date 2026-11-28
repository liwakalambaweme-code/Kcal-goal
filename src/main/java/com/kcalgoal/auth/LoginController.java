package com.kcalgoal.auth;

import com.kcalgoal.auth.LoginDtos.LoginRequest;
import com.kcalgoal.auth.LoginDtos.LoginResponse;
import com.kcalgoal.auth.LoginDtos.MeResponse;
import com.kcalgoal.common.ApiException;
import com.kcalgoal.session.SessionService;
import com.kcalgoal.session.SessionUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class LoginController {

    private static final String BEARER = "Bearer ";

    private final LoginService loginService;
    private final SessionService sessions;

    public LoginController(LoginService loginService, SessionService sessions) {
        this.loginService = loginService;
        this.sessions = sessions;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return loginService.login(request);
    }

    /** Who am I? Also the simplest proof that a token works. */
    @GetMapping("/me")
    public MeResponse me(@RequestHeader(value = "Authorization", required = false) String authorization) {
        SessionUser user = requireUser(authorization);
        return new MeResponse(user.userId(), user.username(), user.email(), user.emailVerified());
    }

    /** Ends this one session. Always 204, even for an unknown token. */
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@RequestHeader(value = "Authorization", required = false) String authorization) {
        if (authorization != null && authorization.startsWith(BEARER)) {
            sessions.revoke(authorization.substring(BEARER.length()).trim());
        }
    }

    /** Ends every session of this user, on every device. */
    @PostMapping("/logout-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logoutAll(@RequestHeader(value = "Authorization", required = false) String authorization) {
        SessionUser user = requireUser(authorization);
        sessions.revokeAll(user.userId());
    }

    private SessionUser requireUser(String authorization) {
        if (authorization == null || !authorization.startsWith(BEARER)) {
            throw ApiException.unauthorized("UNAUTHORIZED", "Please log in again.");
        }
        return sessions.authenticate(authorization.substring(BEARER.length()).trim())
                .orElseThrow(() -> ApiException.unauthorized("UNAUTHORIZED", "Please log in again."));
    }
}
