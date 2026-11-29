package com.kcalgoal.verification;

import java.time.Duration;

/** Anything that can deliver our emails. Swap the implementation to go live. */
public interface EmailSender {
    void sendVerificationCode(String toEmail, String username, String code, Duration validFor);

    void sendLockoutNotice(String toEmail, String username, Duration lockedFor);

    void sendLoginCode(String toEmail, String username, String code, Duration validFor);

    void sendPasswordResetCode(String toEmail, String username, String code, Duration validFor);

    void sendPasswordChangedNotice(String toEmail, String username);
}