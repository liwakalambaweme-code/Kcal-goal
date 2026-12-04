package com.kcalgoal.social;

import com.kcalgoal.common.ApiException;
import java.math.BigInteger;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.KeyFactory;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.RSAPublicKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Downloads Google's and Apple's public keys and keeps them for an hour. */
@Component
public class HttpJwksSource implements JwksSource {

    private static final Duration MAX_AGE = Duration.ofHours(1);
    private static final Duration MIN_REFETCH = Duration.ofMinutes(1);

    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final Map<Provider, Map<String, RSAPublicKey>> cache = new HashMap<>();
    private final Map<Provider, Instant> fetchedAt = new HashMap<>();

    private static String url(Provider p) {
        return p == Provider.GOOGLE ? "https://www.googleapis.com/oauth2/v3/certs" : "https://appleid.apple.com/auth/keys";
    }

    @Override
    public synchronized RSAPublicKey key(Provider provider, String keyId) {
        Instant now = Instant.now();
        Instant last = fetchedAt.get(provider);
        RSAPublicKey cached = cache.getOrDefault(provider, Map.of()).get(keyId);
        boolean fresh = last != null && last.plus(MAX_AGE).isAfter(now);
        if (cached != null && fresh) {
            return cached;
        }
        // unknown key or stale list: fetch again (but not more than once a minute)
        if (last == null || last.plus(MIN_REFETCH).isBefore(now)) {
            cache.put(provider, download(provider));
            fetchedAt.put(provider, now);
        }
        return cache.getOrDefault(provider, Map.of()).get(keyId);
    }

    private Map<String, RSAPublicKey> download(Provider provider) {
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(url(provider))).timeout(Duration.ofSeconds(5)).GET().build();
            HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) {
                throw new IllegalStateException("status " + res.statusCode());
            }
            return parseKeys(res.body());
        } catch (Exception e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw ApiException.serviceUnavailable("SOCIAL_LOGIN_UNAVAILABLE",
                    "Sign-in with " + provider.name().toLowerCase() + " is not available right now. Please try again.");
        }
    }

    /** Reads {"keys":[{"kid":"..","kty":"RSA","n":"..","e":".."}, ...]}. */
    static Map<String, RSAPublicKey> parseKeys(String json) throws Exception {
        Map<String, RSAPublicKey> keys = new HashMap<>();
        Object list = MiniJson.parseObject(json).get("keys");
        if (!(list instanceof List<?> items)) {
            return keys;
        }
        KeyFactory factory = KeyFactory.getInstance("RSA");
        for (Object item : items) {
            if (item instanceof Map<?, ?> m && "RSA".equals(m.get("kty")) && m.get("kid") instanceof String kid
                    && m.get("n") instanceof String n && m.get("e") instanceof String e) {
                BigInteger modulus = new BigInteger(1, Base64.getUrlDecoder().decode(n));
                BigInteger exponent = new BigInteger(1, Base64.getUrlDecoder().decode(e));
                keys.put(kid, (RSAPublicKey) factory.generatePublic(new RSAPublicKeySpec(modulus, exponent)));
            }
        }
        return keys;
    }
}
