package com.kcalgoal.verification;

import java.time.Duration;

/** Anything that can deliver our emails. Swap the implementation to go live. */
public interface EmailSender {
    void sendVerificationCode(String toEmail, String username, String code, Duration validFor);

    void sendLockoutNotice(String toEmail, String username, Duration lockedFor);
}