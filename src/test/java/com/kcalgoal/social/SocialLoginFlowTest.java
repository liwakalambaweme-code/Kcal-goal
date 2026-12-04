package com.kcalgoal.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.kcalgoal.testsupport.ApiTestBase;
import com.kcalgoal.testsupport.TestJwt;
import java.security.KeyPair;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "kcalgoal.social.google-client-ids=test-google-client")
class SocialLoginFlowTest extends ApiTestBase {

    private static final KeyPair KEYS = TestJwt.newKeyPair();
    private static final String ISS = "https://accounts.google.com";

    /** Replaces the download of Google's real keys with our own test key. */
    @TestConfiguration
    static class FixedKeys {
        @Bean
        @Primary
        JwksSource testJwks() {
            return (provider, kid) -> "test-kid".equals(kid) ? (RSAPublicKey) KEYS.getPublic() : null;
        }
    }

    private static String token(String aud, long exp, String sub, String email, boolean verified) {
        return TestJwt.sign(KEYS, "test-kid", TestJwt.claims(ISS, aud, exp, sub, email, verified));
    }

    private static long later() {
        return Instant.now().plusSeconds(3600).getEpochSecond();
    }

    private String request(String provider, String idToken, Boolean terms) {
        return "{\"provider\":\"" + provider + "\",\"idToken\":\"" + idToken + "\""
                + (terms == null ? "" : ",\"termsAccepted\":" + terms) + "}";
    }

    @Test
    void aNewPersonCanCreateAnAccountWithGoogle() throws Exception {
        String t = token("test-google-client", later(), "g-100", "newbie@example.com", true);
        post("/api/v1/auth/social", null, request("GOOGLE", t, false)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TERMS_REQUIRED"));

        String login = body(post("/api/v1/auth/social", null, request("GOOGLE", t, true)).andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("newbie@example.com")).andExpect(jsonPath("$.emailVerified").value(true)));
        String session = JsonPath.read(login, "$.token");
        String username = JsonPath.read(login, "$.username");
        assertTrue(username.startsWith("newbie"), username);
        get("/api/v1/auth/me", session).andExpect(status().isOk());

        // the same Google account signs straight back in (no terms needed the second time)
        String again = body(post("/api/v1/auth/social", null, request("GOOGLE", t, null)).andExpect(status().isOk()));
        assertEquals((String) JsonPath.read(login, "$.userId"), (String) JsonPath.read(again, "$.userId"));
    }

    @Test
    void googleLinksToAnExistingAccountWithTheSameEmail() throws Exception {
        String session = signUp("alice");
        String me = body(get("/api/v1/auth/me", session));
        String t = token("test-google-client", later(), "g-200", "alice@example.com", true);
        String login = body(post("/api/v1/auth/social", null, request("GOOGLE", t, null)).andExpect(status().isOk()));
        assertEquals((String) JsonPath.read(me, "$.userId"), (String) JsonPath.read(login, "$.userId"));
    }

    @Test
    void badTokensAreRefused() throws Exception {
        post("/api/v1/auth/social", null, request("GOOGLE", token("someone-elses-app", later(), "g-1", "a@b.com", true), true))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_ID_TOKEN"));
        post("/api/v1/auth/social", null, request("GOOGLE", token("test-google-client", Instant.now().minusSeconds(7200).getEpochSecond(), "g-1", "a@b.com", true), true))
                .andExpect(status().isUnauthorized());
        post("/api/v1/auth/social", null, request("GOOGLE", "garbage", true)).andExpect(status().isUnauthorized());
        // the provider did not confirm the email
        post("/api/v1/auth/social", null, request("GOOGLE", token("test-google-client", later(), "g-2", "x@y.com", false), true))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("EMAIL_NOT_VERIFIED_BY_PROVIDER"));
        post("/api/v1/auth/social", null, "{\"provider\":\"GOOGLE\"}").andExpect(status().isBadRequest());
    }

    @Test
    void appleIsNotConfiguredInTests() throws Exception {
        post("/api/v1/auth/social", null, request("APPLE", "a.b.c", true)).andExpect(status().is(503))
                .andExpect(jsonPath("$.code").value("SOCIAL_LOGIN_NOT_CONFIGURED"));
    }
}
