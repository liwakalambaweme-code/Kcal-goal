package com.kcalgoal.auth;

import com.kcalgoal.verification.EmailSender;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Test stand-in for email: remembers the latest code sent to each address. */
@Component
@Profile("test")
public class CapturingEmailSender implements EmailSender {

    private final Map<String, String> lastCode = new ConcurrentHashMap<>();

    @Override
    public void sendVerificationCode(String toEmail, String username, String code, Duration validFor) {
        lastCode.put(toEmail, code);
    }

    public String lastCodeFor(String email) {
        return lastCode.get(email);
    }

    public void clear() {
        lastCode.clear();
    }
}