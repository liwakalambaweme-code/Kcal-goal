package com.kcalgoal.auth;

import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"local", "test"})
class LoginFlowTest {

    private static final String PASSWORD = "Passw0rdOK";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired CapturingEmailSender mail;

    @BeforeEach
    void clean() {
        jdbc.execute("TRUNCATE TABLE users CASCADE");
        mail.clear();
    }

    // ---------- helpers ----------

    private ResultActions postJson(String path, String json) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post(path)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private void register(String username, String email) throws Exception {
        postJson("/api/v1/auth/register", """
                {"username":"%s","email":"%s","password":"%s","passwordConfirm":"%s","termsAccepted":true}
                """.formatted(username, email, PASSWORD, PASSWORD)).andExpect(status().isCreated());
    }

    private void verifyEmail(String email) throws Exception {
        postJson("/api/v1/auth/verify-email", """
                {"email":"%s","code":"%s"}""".formatted(email, mail.lastCodeFor(email)))
                .andExpect(status().isOk());
    }

    private ResultActions login(String identifier, String password) throws Exception {
        return postJson("/api/v1/auth/login", """
                {"identifier":"%s","password":"%s"}""".formatted(identifier, password));
    }

    private String loginToken(String identifier) throws Exception {
        String body = login(identifier, PASSWORD).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private ResultActions me(String token) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get("/api/v1/auth/me")
                .header("Authorization", "Bearer " + token));
    }

    private ResultActions post(String path, String token) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post(path).header("Authorization", "Bearer " + token));
    }

    private void wrongPasswords(String identifier, int times) throws Exception {
        for (int i = 0; i < times; i++) {
            login(identifier, "Wrong1234");
        }
    }

    // ---------- login ----------

    @Test
    void loginWithUsernameWorksEvenBeforeVerification() throws Exception {
        register("mbaweme", "m@example.com");
        login("MBAWEME", PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.username").value("mbaweme"))
                .andExpect(jsonPath("$.emailVerified").value(false));
    }

    @Test
    void loginWithEmailWorksAndShowsVerified() throws Exception {
        register("mbaweme", "m@example.com");
        verifyEmail("m@example.com");
        login("M@Example.com", PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.emailVerified").value(true));
    }

    @Test
    void onlyAHashOfTheTokenIsStored() throws Exception {
        register("mbaweme", "m@example.com");
        String token = loginToken("mbaweme");
        String stored = jdbc.queryForObject("SELECT token_hash FROM sessions", String.class);
        assertNotEquals(token, stored);
        assertEquals(64, stored.length());
    }

    @Test
    void wrongPasswordAndUnknownUserGetTheSameAnswer() throws Exception {
        register("mbaweme", "m@example.com");
        login("mbaweme", "Wrong1234")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.message").value("Incorrect details"));
        login("nobody", "Wrong1234")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.message").value("Incorrect details"));
    }

    @Test
    void blankFieldsAreRejected() throws Exception {
        login("", "")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    // ---------- sessions ----------

    @Test
    void meNeedsAValidToken() throws Exception {
        register("mbaweme", "m@example.com");
        String token = loginToken("mbaweme");
        me(token).andExpect(status().isOk()).andExpect(jsonPath("$.username").value("mbaweme"));
        mvc.perform(MockMvcRequestBuilders.get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
        me("not-a-real-token").andExpect(status().isUnauthorized());
    }

    @Test
    void logoutEndsOnlyThatSession() throws Exception {
        register("mbaweme", "m@example.com");
        String phone = loginToken("mbaweme");
        String laptop = loginToken("mbaweme");
        post("/api/v1/auth/logout", phone).andExpect(status().isNoContent());
        me(phone).andExpect(status().isUnauthorized());
        me(laptop).andExpect(status().isOk());
    }

    @Test
    void logoutAllEndsEverySession() throws Exception {
        register("mbaweme", "m@example.com");
        String phone = loginToken("mbaweme");
        String laptop = loginToken("mbaweme");
        post("/api/v1/auth/logout-all", phone).andExpect(status().isNoContent());
        me(phone).andExpect(status().isUnauthorized());
        me(laptop).andExpect(status().isUnauthorized());
    }

    @Test
    void sessionExpiresAfterLongInactivity() throws Exception {
        register("mbaweme", "m@example.com");
        String token = loginToken("mbaweme");
        jdbc.update("UPDATE sessions SET last_used_at = now() - interval '31 days'");
        me(token).andExpect(status().isUnauthorized());
    }

    // ---------- lockout ----------

    @Test
    void fifthWrongPasswordLocksAndSendsOneNotice() throws Exception {
        register("mbaweme", "m@example.com");
        wrongPasswords("mbaweme", 4);
        assertNull(mail.lockoutNoticeFor("m@example.com"));

        login("mbaweme", "Wrong1234")
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("ACCOUNT_LOCKED"))
                .andExpect(jsonPath("$.retryAfterSeconds").exists());
        assertEquals(Duration.ofMinutes(15), mail.lockoutNoticeFor("m@example.com"));

        // while locked, even the right password is refused
        login("mbaweme", PASSWORD).andExpect(status().isTooManyRequests());
    }

    @Test
    void loginWorksAgainAfterLockEndsAndCountersReset() throws Exception {
        register("mbaweme", "m@example.com");
        wrongPasswords("mbaweme", 5);
        jdbc.update("UPDATE users SET locked_until = now() - interval '1 second'");

        login("mbaweme", PASSWORD).andExpect(status().isOk());
        assertEquals(0, jdbc.queryForObject("SELECT lockout_count FROM users", Integer.class));
        assertEquals(0, jdbc.queryForObject("SELECT failed_login_attempts FROM users", Integer.class));
        assertNull(jdbc.queryForObject("SELECT locked_until FROM users", java.sql.Timestamp.class));
    }

    @Test
    void secondLockoutIsLongerThanTheFirst() throws Exception {
        register("mbaweme", "m@example.com");
        wrongPasswords("mbaweme", 5);                       // first lock: 15 minutes
        jdbc.update("UPDATE users SET locked_until = now() - interval '1 second'");

        wrongPasswords("mbaweme", 4);
        login("mbaweme", "Wrong1234")                       // second lock: 30 minutes
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.retryAfterSeconds").value(greaterThan(1700)))
                .andExpect(jsonPath("$.retryAfterSeconds").value(lessThanOrEqualTo(1801)));
        assertEquals(2, jdbc.queryForObject("SELECT lockout_count FROM users", Integer.class));
        assertEquals(Duration.ofMinutes(30), mail.lockoutNoticeFor("m@example.com"));
        assertNotNull(jdbc.queryForObject("SELECT locked_until FROM users", java.sql.Timestamp.class));
    }
}