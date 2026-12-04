package com.kcalgoal.account;

import com.kcalgoal.common.CurrentUser;
import com.kcalgoal.session.SessionUser;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/account")
public class AccountController {

    private final AccountService service;

    public AccountController(AccountService service) {
        this.service = service;
    }

    /** Closes the account now; permanent deletion follows after 30 days unless the person logs in again. */
    @PostMapping("/deletion")
    public AccountDtos.DeletionResponse requestDeletion(@CurrentUser SessionUser user,
                                                        @RequestBody(required = false) AccountDtos.DeletionRequest req) {
        return service.requestDeletion(user.userId(), req == null ? null : req.password());
    }
}
