package com.kcalgoal.verification;

import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * DEVELOPMENT STUB: prints emails to the console instead of sending them.
 * Replace with a real provider before production (tests use their own capturing sender).
 * Never log codes in production.
 */
@Component
@Profile("!test")
public class LoggingEmailSender implements EmailSender {

    private static final Logger log = LoggerFactory.getLogger(LoggingEmailSender.class);

    @Override
    public void sendVerificationCode(String toEmail, String username, String code, Duration validFor) {
        log.info("[DEV EMAIL STUB] To: {} | Hi {}, your verification code is {} (valid {} minutes)",
                toEmail, username, code, validFor.toMinutes());
    }

    @Override
    public void sendLockoutNotice(String toEmail, String username, Duration lockedFor) {
        log.info("[DEV EMAIL STUB] To: {} | Hi {}, too many wrong passwords. Login is paused for {} minutes.",
                toEmail, username, lockedFor.toMinutes());
    }

    @Override
    public void sendLoginCode(String toEmail, String username, String code, Duration validFor) {
        log.info("[DEV EMAIL STUB] To: {} | Hi {}, your login code is {} (valid {} minutes)",
                toEmail, username, code, validFor.toMinutes());
    }

    @Override
    public void sendPasswordResetCode(String toEmail, String username, String code, Duration validFor) {
        log.info("[DEV EMAIL STUB] To: {} | Hi {}, your password reset code is {} (valid {} minutes)",
                toEmail, username, code, validFor.toMinutes());
    }

    @Override
    public void sendPasswordChangedNotice(String toEmail, String username) {
        log.info("[DEV EMAIL STUB] To: {} | Hi {}, your password was just changed. If this was not you, reset it now.",
                toEmail, username);
    }
}