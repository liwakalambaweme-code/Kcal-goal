package com.kcalgoal.auth;

import com.kcalgoal.auth.AuthDtos.MessageResponse;
import com.kcalgoal.auth.LoginDtos.LoginResponse;
import com.kcalgoal.auth.RecoveryDtos.ChangePasswordRequest;
import com.kcalgoal.auth.RecoveryDtos.LoginCodeRequest;
import com.kcalgoal.auth.RecoveryDtos.LoginCodeVerifyRequest;
import com.kcalgoal.auth.RecoveryDtos.PasswordResetConfirmRequest;
import com.kcalgoal.auth.RecoveryDtos.PasswordResetRequest;
import com.kcalgoal.common.ApiException;
import com.kcalgoal.session.SessionService;
import com.kcalgoal.session.SessionUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class RecoveryController {

    private static final String BEARER = "Bearer ";
    private static final String SENT = "If that account can use email codes, a code is on its way.";

    private final AccountRecoveryService recovery;
    private final SessionService sessions;

    public RecoveryController(AccountRecoveryService recovery, SessionService sessions) {
        this.recovery = recovery;
        this.sessions = sessions;
    }

    @PostMapping("/login-code/request")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public MessageResponse requestLoginCode(@Valid @RequestBody LoginCodeRequest request) {
        recovery.requestLoginCode(request.identifier());
        return new MessageResponse(SENT);
    }

    @PostMapping("/login-code/verify")
    public LoginResponse verifyLoginCode(@Valid @RequestBody LoginCodeVerifyRequest request) {
        return recovery.loginWithCode(request.identifier(), request.code());
    }

    @PostMapping("/password-reset/request")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public MessageResponse requestPasswordReset(@Valid @RequestBody PasswordResetRequest request) {
        recovery.requestPasswordReset(request.email());
        return new MessageResponse(SENT);
    }

    @PostMapping("/password-reset/confirm")
    public MessageResponse confirmPasswordReset(@Valid @RequestBody PasswordResetConfirmRequest request) {
        recovery.resetPassword(request);
        return new MessageResponse("Password updated. Please log in.");
    }

    @PostMapping("/change-password")
    public MessageResponse changePassword(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody ChangePasswordRequest request) {
        if (authorization == null || !authorization.startsWith(BEARER)) {
            throw ApiException.unauthorized("UNAUTHORIZED", "Please log in again.");
        }
        String token = authorization.substring(BEARER.length()).trim();
        SessionUser user = sessions.authenticate(token)
                .orElseThrow(() -> ApiException.unauthorized("UNAUTHORIZED", "Please log in again."));
        recovery.changePassword(user.userId(), token, request);
        return new MessageResponse("Password updated.");
    }
}