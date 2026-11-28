package com.kcalgoal.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/** Drives the real HTTP endpoints against the real (test) Postgres database. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"local", "test"})
class AuthFlowTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired CapturingEmailSender mail;
    @Autowired PasswordEncoder encoder;

    @BeforeEach
    void clean() {
        jdbc.execute("TRUNCATE TABLE users CASCADE");
        mail.clear();
    }

    // ---------- helpers ----------

    private ResultActions post(String path, String json) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post(path)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private String registerJson(String username, String email, String password, String confirm, boolean terms) {
        return """
                {"username":"%s","email":"%s","password":"%s","passwordConfirm":"%s","termsAccepted":%s}
                """.formatted(username, email, password, confirm, terms);
    }

    private ResultActions register(String username, String email) throws Exception {
        return post("/api/v1/auth/register", registerJson(username, email, "Passw0rdOK", "Passw0rdOK", true));
    }

    private ResultActions verify(String email, String code) throws Exception {
        return post("/api/v1/auth/verify-email", """
                {"email":"%s","code":"%s"}""".formatted(email, code));
    }

    private ResultActions resend(String email) throws Exception {
        return post("/api/v1/auth/resend-verification", """
                {"email":"%s"}""".formatted(email));
    }

    private void ageLatestCode(String email, int seconds) {
        jdbc.update("UPDATE email_verification_codes SET created_at = created_at - make_interval(secs => ?) "
                + "WHERE email = ?", seconds, email);
    }

    private String wrongCodeFor(String realCode) {
        return realCode.equals("000000") ? "111111" : "000000";
    }

    // ---------- registration ----------

    @Test
    void registerCreatesUnverifiedUserAndSendsCode() throws Exception {
        register("mbaweme", "Mbaweme@Example.com")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("mbaweme@example.com"))
                .andExpect(jsonPath("$.userId").exists());

        Map<String, Object> row = jdbc.queryForMap("SELECT * FROM users");
        assertNull(row.get("email_verified_at"));
        assertEquals("ACTIVE", row.get("status"));
        assertEquals("1.0", row.get("terms_version"));
        assertNotNull(row.get("terms_accepted_at"));
        String hash = (String) row.get("password_hash");
        assertNotEquals("Passw0rdOK", hash);
        assertTrue(encoder.matches("Passw0rdOK", hash));

        String code = mail.lastCodeFor("mbaweme@example.com");
        assertTrue(code.matches("\\d{6}"));
        String stored = jdbc.queryForObject("SELECT code_hash FROM email_verification_codes", String.class);
        assertNotEquals(code, stored);
        assertEquals(64, stored.length());
    }

    @Test
    void usernameTakenIgnoringCase() throws Exception {
        register("Mbaweme", "a@example.com").andExpect(status().isCreated());
        register("mbaweme", "b@example.com")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("USERNAME_TAKEN"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("username"));
    }

    @Test
    void verifiedEmailCannotRegisterAgain() throws Exception {
        register("first", "a@example.com").andExpect(status().isCreated());
        verify("a@example.com", mail.lastCodeFor("a@example.com")).andExpect(status().isOk());
        register("second", "A@example.com")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_TAKEN"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("email"));
    }

    @Test
    void retryWithUnverifiedEmailReplacesPendingAttempt() throws Exception {
        register("oldname", "a@example.com").andExpect(status().isCreated());
        String oldCode = mail.lastCodeFor("a@example.com");
        ageLatestCode("a@example.com", 120); // get past the resend cooldown

        register("newname", "a@example.com").andExpect(status().isCreated());
        assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM users", Integer.class));
        assertEquals("newname", jdbc.queryForObject("SELECT username FROM users", String.class));

        String newCode = mail.lastCodeFor("a@example.com");
        if (!newCode.equals(oldCode)) {
            verify("a@example.com", oldCode).andExpect(status().isBadRequest());
        }
        verify("a@example.com", newCode).andExpect(status().isOk());
    }

    @Test
    void validationErrorsAreReportedPerField() throws Exception {
        post("/api/v1/auth/register", registerJson("a@b", "not-an-email", "short", "different", false))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[?(@.field=='username')]").exists())
                .andExpect(jsonPath("$.fieldErrors[?(@.field=='email')]").exists())
                .andExpect(jsonPath("$.fieldErrors[?(@.field=='password')]").exists());
    }

    @Test
    void passwordNeedsLetterAndNumber() throws Exception {
        post("/api/v1/auth/register", registerJson("tester", "t@example.com", "onlyletters", "onlyletters", true))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("password"));
        post("/api/v1/auth/register", registerJson("tester", "t@example.com", "12345678", "12345678", true))
                .andExpect(status().isBadRequest());
    }

    @Test
    void passwordConfirmationMustMatch() throws Exception {
        post("/api/v1/auth/register", registerJson("tester", "t@example.com", "Passw0rdOK", "Passw0rdNO", true))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("passwordConfirm"));
    }

    @Test
    void termsMustBeAccepted() throws Exception {
        post("/api/v1/auth/register", registerJson("tester", "t@example.com", "Passw0rdOK", "Passw0rdOK", false))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("termsAccepted"));
    }

    @Test
    void blockedUsernameGetsNeutralMessage() throws Exception {
        register("adm1n", "t@example.com")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("USERNAME_UNAVAILABLE"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("This username isn't available"));
    }

    @Test
    void unicodeUsernamesAreAllowed() throws Exception {
        register("Mwila_Zambia_🇿🇲", "z@example.com").andExpect(status().isCreated());
    }

    // ---------- verification ----------

    @Test
    void correctCodeVerifiesEmail() throws Exception {
        register("tester", "t@example.com").andExpect(status().isCreated());
        verify("t@example.com", mail.lastCodeFor("t@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verified").value(true));
        assertNotNull(jdbc.queryForObject("SELECT email_verified_at FROM users", java.sql.Timestamp.class));
        assertNotNull(jdbc.queryForObject("SELECT consumed_at FROM email_verification_codes", java.sql.Timestamp.class));
    }

    @Test
    void wrongCodeCountsDownAttempts() throws Exception {
        register("tester", "t@example.com").andExpect(status().isCreated());
        String wrong = wrongCodeFor(mail.lastCodeFor("t@example.com"));
        verify("t@example.com", wrong)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_CODE"))
                .andExpect(jsonPath("$.attemptsRemaining").value(4));
        assertEquals(1, jdbc.queryForObject("SELECT failed_attempts FROM email_verification_codes", Integer.class));
    }

    @Test
    void fifthWrongAttemptNullifiesTheCode() throws Exception {
        register("tester", "t@example.com").andExpect(status().isCreated());
        String real = mail.lastCodeFor("t@example.com");
        String wrong = wrongCodeFor(real);
        for (int i = 0; i < 4; i++) {
            verify("t@example.com", wrong).andExpect(jsonPath("$.code").value("INVALID_CODE"));
        }
        verify("t@example.com", wrong).andExpect(jsonPath("$.code").value("CODE_NOT_ACTIVE"));
        // even the correct code is dead now
        verify("t@example.com", real).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CODE_NOT_ACTIVE"));
        assertNotNull(jdbc.queryForObject("SELECT invalidated_at FROM email_verification_codes", java.sql.Timestamp.class));
    }

    @Test
    void expiredCodeIsRejected() throws Exception {
        register("tester", "t@example.com").andExpect(status().isCreated());
        jdbc.update("UPDATE email_verification_codes SET expires_at = now() - interval '1 minute'");
        verify("t@example.com", mail.lastCodeFor("t@example.com"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CODE_EXPIRED"));
    }

    @Test
    void unknownEmailLooksLikeAnyOtherFailure() throws Exception {
        verify("nobody@example.com", "123456")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CODE_NOT_ACTIVE"));
    }

    @Test
    void codeMustBeSixDigits() throws Exception {
        verify("t@example.com", "12ab").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    // ---------- resend ----------

    @Test
    void resendIsBlockedDuringCooldown() throws Exception {
        register("tester", "t@example.com").andExpect(status().isCreated());
        resend("t@example.com")
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("RESEND_COOLDOWN"))
                .andExpect(jsonPath("$.retryAfterSeconds").exists());
    }

    @Test
    void resendAfterCooldownNullifiesOldCodeAndIssuesNewOne() throws Exception {
        register("tester", "t@example.com").andExpect(status().isCreated());
        String oldCode = mail.lastCodeFor("t@example.com");
        ageLatestCode("t@example.com", 120);

        resend("t@example.com").andExpect(status().isAccepted());
        String newCode = mail.lastCodeFor("t@example.com");
        assertEquals(1, jdbc.queryForObject(
                "SELECT count(*) FROM email_verification_codes WHERE invalidated_at IS NULL AND consumed_at IS NULL",
                Integer.class));
        if (!newCode.equals(oldCode)) {
            verify("t@example.com", oldCode).andExpect(status().isBadRequest());
        }
        verify("t@example.com", newCode).andExpect(status().isOk());
    }

    @Test
    void hourlyCapStopsEndlessResends() throws Exception {
        register("tester", "t@example.com").andExpect(status().isCreated());
        for (int i = 0; i < 4; i++) { // 1 from registration + 4 = 5 codes this hour
            ageLatestCode("t@example.com", 120);
            resend("t@example.com").andExpect(status().isAccepted());
        }
        ageLatestCode("t@example.com", 120);
        resend("t@example.com")
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("RESEND_LIMIT"));
    }

    @Test
    void resendForUnknownOrVerifiedEmailLooksIdentical() throws Exception {
        resend("nobody@example.com").andExpect(status().isAccepted());
        register("tester", "t@example.com").andExpect(status().isCreated());
        verify("t@example.com", mail.lastCodeFor("t@example.com")).andExpect(status().isOk());
        resend("t@example.com").andExpect(status().isAccepted());
    }
}