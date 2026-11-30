package com.kcalgoal.common;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Put this on a controller parameter of type SessionUser to receive the logged-in user:
 * {@code public ProfileResponse get(@CurrentUser SessionUser user)}.
 * A missing or invalid token becomes a 401 before the method runs.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface CurrentUser {
}