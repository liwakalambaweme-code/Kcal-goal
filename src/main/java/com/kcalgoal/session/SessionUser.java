package com.kcalgoal.session;

import java.util.UUID;

/** Who a valid session belongs to (a plain copy, safe to use after the database call ends). */
public record SessionUser(UUID userId, String username, String email, boolean emailVerified) {
}
