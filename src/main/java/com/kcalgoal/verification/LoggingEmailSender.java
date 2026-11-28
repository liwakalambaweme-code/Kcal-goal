package com.kcalgoal.verification;

import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * DEVELOPMENT STUB: prints the code to the console instead of emailing it.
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
}