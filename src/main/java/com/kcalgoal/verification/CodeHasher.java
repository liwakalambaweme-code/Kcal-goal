package com.kcalgoal.verification;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

/**
 * Makes 6-digit codes and turns them into keyed hashes (HMAC-SHA256, 64 hex chars).
 * A 6-digit code has only a million possibilities, so a plain hash could be reversed
 * instantly; the secret key stops anyone with a copy of the table from doing that.
 */
@Component
public class CodeHasher {

    private final SecureRandom random = new SecureRandom();
    private final byte[] secret;

    public CodeHasher(VerificationProperties props) {
        this.secret = props.hmacSecret().getBytes(StandardCharsets.UTF_8);
    }

    public String newCode() {
        return String.format("%06d", random.nextInt(1_000_000));
    }

    public String hash(UUID userId, String code) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            byte[] out = mac.doFinal((userId + ":" + code).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(out);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HMAC unavailable", e);
        }
    }

    /** Constant-time comparison so response timing reveals nothing. */
    public boolean matches(UUID userId, String code, String storedHash) {
        return MessageDigest.isEqual(
                hash(userId, code).getBytes(StandardCharsets.UTF_8),
                storedHash.getBytes(StandardCharsets.UTF_8));
    }
}