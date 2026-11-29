package com.kcalgoal.session;

import com.kcalgoal.user.User;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Login tokens. The raw token goes to the phone once; the database keeps only its
 * SHA-256 hash, so a leaked table cannot be used to log in. The token is 32 random
 * bytes, so (unlike a 6-digit code) a plain hash is safe.
 */
@Service
public class SessionService {

    private final UserSessionRepository sessions;
    private final SessionProperties props;
    private final SecureRandom random = new SecureRandom();

    public SessionService(UserSessionRepository sessions, SessionProperties props) {
        this.sessions = sessions;
        this.props = props;
    }

    /** Starts a session and returns the raw token (the only time it exists in readable form). */
    @Transactional
    public String create(User user) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sessions.save(new UserSession(user, hash(token), Instant.now()));
        return token;
    }

    /** Returns the owner if the token is real, not logged out, and not idle for too long. */
    @Transactional
    public Optional<SessionUser> authenticate(String rawToken) {
        Instant now = Instant.now();
        return sessions.findByTokenHash(hash(rawToken))
                .filter(s -> s.getRevokedAt() == null)
                .filter(s -> s.getLastUsedAt().plus(props.inactivityTimeout()).isAfter(now))
                .map(s -> {
                    if (s.getLastUsedAt().isBefore(now.minus(Duration.ofMinutes(1)))) {
                        s.touch(now); // keeps an active session alive without writing on every request
                    }
                    User u = s.getUser();
                    return new SessionUser(u.getId(), u.getUsername(), u.getEmail(), u.isEmailVerified());
                });
    }

    @Transactional
    public void revoke(String rawToken) {
        sessions.findByTokenHash(hash(rawToken)).ifPresent(s -> {
            if (s.getRevokedAt() == null) {
                s.revoke(Instant.now());
            }
        });
    }

    @Transactional
    public void revokeAll(UUID userId) {
        sessions.revokeAllForUser(userId, Instant.now());
    }

        /** Ends every session of this user except the one this token belongs to. */
    @Transactional
    public void revokeOthers(String rawToken) {
        sessions.findByTokenHash(hash(rawToken)).ifPresent(
                s -> sessions.revokeOthers(s.getUser().getId(), s.getId(), Instant.now()));
    }
    
    private static String hash(String token) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}