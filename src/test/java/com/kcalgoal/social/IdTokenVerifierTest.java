package com.kcalgoal.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.kcalgoal.common.ApiException;
import com.kcalgoal.testsupport.TestJwt;
import java.security.KeyPair;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class IdTokenVerifierTest {

    private static final KeyPair GOOD = TestJwt.newKeyPair();
    private static final KeyPair OTHER = TestJwt.newKeyPair();
    private static final Instant NOW = Instant.parse("2026-12-03T12:00:00Z");
    private static final long FUTURE = NOW.plusSeconds(3600).getEpochSecond();
    private static final long PAST = NOW.minusSeconds(3600).getEpochSecond();
    private static final String GOOGLE_ISS = "https://accounts.google.com";

    /** Knows one key, with id "kid1". */
    private final JwksSource keys = (provider, kid) -> "kid1".equals(kid) ? (RSAPublicKey) GOOD.getPublic() : null;
    private final IdTokenVerifier verifier = new IdTokenVerifier(keys, "google-client, other-client", "com.example.app");

    private static void assertCode(String code, Runnable r) {
        ApiException e = assertThrows(ApiException.class, r::run);
        assertEquals(code, e.getCode());
    }

    @Test
    void aGoodGoogleTokenIsAccepted() {
        String token = TestJwt.sign(GOOD, "kid1", TestJwt.claims(GOOGLE_ISS, "google-client", FUTURE, "sub-1", "Mum@Example.com", true));
        var who = verifier.verify(Provider.GOOGLE, token, NOW);
        assertEquals("sub-1", who.subject());
        assertEquals("mum@example.com", who.email());
        assertTrue(who.emailVerified());
    }

    @Test
    void appleSendsTheAudienceAsAListAndVerifiedAsText() {
        String claims = "{\"iss\":\"https://appleid.apple.com\",\"aud\":[\"x\",\"com.example.app\"],\"exp\":" + FUTURE
                + ",\"sub\":\"a1\",\"email\":\"a@privaterelay.appleid.com\",\"email_verified\":\"true\"}";
        var who = verifier.verify(Provider.APPLE, TestJwt.sign(GOOD, "kid1", claims), NOW);
        assertEquals("a1", who.subject());
        assertTrue(who.emailVerified());
    }

    @Test
    void aTokenSignedWithAnotherKeyIsRefused() {
        String token = TestJwt.sign(OTHER, "kid1", TestJwt.claims(GOOGLE_ISS, "google-client", FUTURE, "s", "a@b.com", true));
        assertCode("INVALID_ID_TOKEN", () -> verifier.verify(Provider.GOOGLE, token, NOW));
    }

    @Test
    void aTamperedPayloadIsRefused() {
        String token = TestJwt.sign(GOOD, "kid1", TestJwt.claims(GOOGLE_ISS, "google-client", FUTURE, "s", "a@b.com", true));
        String[] p = token.split("\\.");
        String forged = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(
                TestJwt.claims(GOOGLE_ISS, "google-client", FUTURE, "someone-else", "a@b.com", true).getBytes());
        assertCode("INVALID_ID_TOKEN", () -> verifier.verify(Provider.GOOGLE, p[0] + "." + forged + "." + p[2], NOW));
    }

    @Test
    void otherAlgorithmsAreRefused() {
        String claims = TestJwt.claims(GOOGLE_ISS, "google-client", FUTURE, "s", "a@b.com", true);
        assertCode("INVALID_ID_TOKEN", () -> verifier.verify(Provider.GOOGLE, TestJwt.sign(GOOD, "kid1", "none", claims), NOW));
        assertCode("INVALID_ID_TOKEN", () -> verifier.verify(Provider.GOOGLE, TestJwt.sign(GOOD, "kid1", "HS256", claims), NOW));
    }

    @Test
    void unknownKeyWrongIssuerWrongAudienceAndExpiryAreRefused() {
        assertCode("INVALID_ID_TOKEN", () -> verifier.verify(Provider.GOOGLE,
                TestJwt.sign(GOOD, "nope", TestJwt.claims(GOOGLE_ISS, "google-client", FUTURE, "s", "a@b.com", true)), NOW));
        assertCode("INVALID_ID_TOKEN", () -> verifier.verify(Provider.GOOGLE,
                TestJwt.sign(GOOD, "kid1", TestJwt.claims("https://evil.example", "google-client", FUTURE, "s", "a@b.com", true)), NOW));
        assertCode("INVALID_ID_TOKEN", () -> verifier.verify(Provider.GOOGLE,
                TestJwt.sign(GOOD, "kid1", TestJwt.claims(GOOGLE_ISS, "someone-elses-app", FUTURE, "s", "a@b.com", true)), NOW));
        assertCode("INVALID_ID_TOKEN", () -> verifier.verify(Provider.GOOGLE,
                TestJwt.sign(GOOD, "kid1", TestJwt.claims(GOOGLE_ISS, "google-client", PAST, "s", "a@b.com", true)), NOW));
    }

    @Test
    void garbageIsRefused() {
        assertCode("INVALID_ID_TOKEN", () -> verifier.verify(Provider.GOOGLE, "not-a-token", NOW));
        assertCode("INVALID_ID_TOKEN", () -> verifier.verify(Provider.GOOGLE, "a.b.c", NOW));
        assertCode("INVALID_ID_TOKEN", () -> verifier.verify(Provider.GOOGLE, "", NOW));
    }

    @Test
    void aProviderWithoutAClientIdIsNotConfigured() {
        var none = new IdTokenVerifier(keys, "", "");
        String token = TestJwt.sign(GOOD, "kid1", TestJwt.claims(GOOGLE_ISS, "google-client", FUTURE, "s", "a@b.com", true));
        assertCode("SOCIAL_LOGIN_NOT_CONFIGURED", () -> none.verify(Provider.GOOGLE, token, NOW));
        assertFalse(token.isEmpty());
    }
}
