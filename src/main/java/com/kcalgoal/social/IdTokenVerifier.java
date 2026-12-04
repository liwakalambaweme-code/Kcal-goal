package com.kcalgoal.social;

import com.kcalgoal.common.ApiException;
import java.nio.charset.StandardCharsets;
import java.security.Signature;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Checks a Google or Apple "ID token" (a signed JWT) using only the JDK: the signature (RS256) against the
 * provider's public key, who issued it, who it was made for, and that it has not expired. Tokens signed with
 * any other algorithm (including "none") are refused.
 */
@Component
public class IdTokenVerifier {

    /** What the provider vouches for. */
    public record ExternalIdentity(Provider provider, String subject, String email, boolean emailVerified) {}

    private static final Duration CLOCK_SKEW = Duration.ofMinutes(1);

    private final JwksSource keys;
    private final List<String> googleAudiences;
    private final List<String> appleAudiences;

    public IdTokenVerifier(JwksSource keys,
                           @Value("${kcalgoal.social.google-client-ids:}") String googleClientIds,
                           @Value("${kcalgoal.social.apple-client-id:}") String appleClientId) {
        this.keys = keys;
        this.googleAudiences = split(googleClientIds);
        this.appleAudiences = split(appleClientId);
    }

    private static List<String> split(String csv) {
        return Arrays.stream(csv == null ? new String[0] : csv.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    public ExternalIdentity verify(Provider provider, String idToken, Instant now) {
        List<String> audiences = provider == Provider.GOOGLE ? googleAudiences : appleAudiences;
        if (audiences.isEmpty()) {
            throw ApiException.serviceUnavailable("SOCIAL_LOGIN_NOT_CONFIGURED",
                    "Sign-in with " + provider.name().toLowerCase() + " is not set up yet.");
        }
        try {
            String[] parts = idToken.split("\\.", -1);
            if (parts.length != 3) {
                throw invalid();
            }
            Map<String, Object> header = MiniJson.parseObject(text(parts[0]));
            if (!"RS256".equals(header.get("alg")) || !(header.get("kid") instanceof String kid)) {
                throw invalid();
            }
            RSAPublicKey key = keys.key(provider, kid);
            if (key == null) {
                throw invalid();
            }
            Signature sig = Signature.getInstance("SHA256withRSA");
            sig.initVerify(key);
            sig.update((parts[0] + "." + parts[1]).getBytes(StandardCharsets.US_ASCII));
            if (!sig.verify(Base64.getUrlDecoder().decode(parts[2]))) {
                throw invalid();
            }

            Map<String, Object> claims = MiniJson.parseObject(text(parts[1]));
            if (!issuerOk(provider, claims.get("iss")) || !audienceOk(audiences, claims.get("aud"))) {
                throw invalid();
            }
            if (!(claims.get("exp") instanceof Double exp)
                    || Instant.ofEpochSecond(exp.longValue()).plus(CLOCK_SKEW).isBefore(now)) {
                throw ApiException.unauthorized("INVALID_ID_TOKEN", "The sign-in has expired. Please try again.");
            }
            if (!(claims.get("sub") instanceof String sub) || sub.isBlank()) {
                throw invalid();
            }
            String email = claims.get("email") instanceof String e && !e.isBlank() ? e.toLowerCase() : null;
            Object ev = claims.get("email_verified");
            boolean verified = Boolean.TRUE.equals(ev) || "true".equals(ev);   // Apple sends the string "true"
            return new ExternalIdentity(provider, sub, email, verified);
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            throw invalid();
        }
    }

    private static String text(String base64Url) {
        return new String(Base64.getUrlDecoder().decode(base64Url), StandardCharsets.UTF_8);
    }

    private static boolean issuerOk(Provider provider, Object iss) {
        if (provider == Provider.GOOGLE) {
            return "https://accounts.google.com".equals(iss) || "accounts.google.com".equals(iss);
        }
        return "https://appleid.apple.com".equals(iss);
    }

    private static boolean audienceOk(List<String> allowed, Object aud) {
        if (aud instanceof String s) {
            return allowed.contains(s);
        }
        if (aud instanceof List<?> list) {
            return list.stream().anyMatch(a -> a instanceof String s && allowed.contains(s));
        }
        return false;
    }

    private static ApiException invalid() {
        return ApiException.unauthorized("INVALID_ID_TOKEN", "That sign-in could not be verified.");
    }
}
