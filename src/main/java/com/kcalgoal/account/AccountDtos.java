package com.kcalgoal.account;

import java.time.Instant;

public final class AccountDtos {

    private AccountDtos() {}

    /** password may be left out only for accounts that sign in with Google or Apple. */
    public record DeletionRequest(String password) {}

    public record DeletionResponse(Instant requestedAt, Instant permanentlyDeletedAfter, String message) {}
}
