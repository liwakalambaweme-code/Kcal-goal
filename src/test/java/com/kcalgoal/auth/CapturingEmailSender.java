package com.kcalgoal.auth;

import com.kcalgoal.verification.EmailSender;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Test stand-in for email: remembers the latest code or notice sent to each address. */
@Component
@Profile("test")
public class CapturingEmailSender implements EmailSender {

    private final Map<String, String> verificationCodes = new ConcurrentHashMap<>();
    private final Map<String, String> loginCodes = new ConcurrentHashMap<>();
    private final Map<String, String> resetCodes = new ConcurrentHashMap<>();
    private final Map<String, Duration> lockouts = new ConcurrentHashMap<>();
    private final Set<String> passwordChanged = ConcurrentHashMap.newKeySet();

    @Override
    public void sendVerificationCode(String toEmail, String username, String code, Duration validFor) {
        verificationCodes.put(toEmail, code);
    }

    @Override
    public void sendLockoutNotice(String toEmail, String username, Duration lockedFor) {
        lockouts.put(toEmail, lockedFor);
    }

    @Override
    public void sendLoginCode(String toEmail, String username, String code, Duration validFor) {
        loginCodes.put(toEmail, code);
    }

    @Override
    public void sendPasswordResetCode(String toEmail, String username, String code, Duration validFor) {
        resetCodes.put(toEmail, code);
    }

    @Override
    public void sendPasswordChangedNotice(String toEmail, String username) {
        passwordChanged.add(toEmail);
    }

    /** The email-verification code (kept under this name so older tests still compile). */
    public String lastCodeFor(String email) {
        return verificationCodes.get(email);
    }

    public String lastLoginCodeFor(String email) {
        return loginCodes.get(email);
    }

    public String lastResetCodeFor(String email) {
        return resetCodes.get(email);
    }

    public Duration lockoutNoticeFor(String email) {
        return lockouts.get(email);
    }

    public boolean passwordChangedNoticeSent(String email) {
        return passwordChanged.contains(email);
    }

    public void clear() {
        verificationCodes.clear();
        loginCodes.clear();
        resetCodes.clear();
        lockouts.clear();
        passwordChanged.clear();
    }
}