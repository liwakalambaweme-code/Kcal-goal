package com.kcalgoal.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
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
class RecoveryFlowTest {

    private static final String PASSWORD = "Passw0rdOK";
    private static final String NEW_PASSWORD = "NewPassw0rd";
    private static final String EMAIL = "m@example.com";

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

    private ResultActions postJson(String path, String token, String json) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post(path)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private void registerVerified(String username, String email) throws Exception {
        postJson("/api/v1/auth/register", """
                {"username":"%s","email":"%s","password":"%s","passwordConfirm":"%s","termsAccepted":true}
                """.formatted(username, email, PASSWORD, PASSWORD)).andExpect(status().isCreated());
        postJson("/api/v1/auth/verify-email", """
                {"email":"%s","code":"%s"}""".formatted(email, mail.lastCodeFor(email)))
                .andExpect(status().isOk());
    }

    private void registerUnverified(String username, String email) throws Exception {
        postJson("/api/v1/auth/register", """
                {"username":"%s","email":"%s","password":"%s","passwordConfirm":"%s","termsAccepted":true}
                """.formatted(username, email, PASSWORD, PASSWORD)).andExpect(status().isCreated());
    }

    private ResultActions login(String identifier, String password) throws Exception {
        return postJson("/api/v1/auth/login", """
                {"identifier":"%s","password":"%s"}""".formatted(identifier, password));
    }

    private String tokenOf(ResultActions result) throws Exception {
        String body = result.andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private String loginToken(String identifier) throws Exception {
        return tokenOf(login(identifier, PASSWORD).andExpect(status().isOk()));
    }

    private ResultActions me(String token) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get("/api/v1/auth/me")
                .header("Authorization", "Bearer " + token));
    }

    private ResultActions requestLoginCode(String identifier) throws Exception {
        return postJson("/api/v1/auth/login-code/request", """
                {"identifier":"%s"}""".formatted(identifier));
    }

    private ResultActions verifyLoginCode(String identifier, String code) throws Exception {
        return postJson("/api/v1/auth/login-code/verify", """
                {"identifier":"%s","code":"%s"}""".formatted(identifier, code));
    }

    private ResultActions requestReset(String email) throws Exception {
        return postJson("/api/v1/auth/password-reset/request", """
                {"email":"%s"}""".formatted(email));
    }

    private ResultActions confirmReset(String email, String code, String password, String confirm) throws Exception {
        return postJson("/api/v1/auth/password-reset/confirm", """
                {"email":"%s","code":"%s","newPassword":"%s","newPasswordConfirm":"%s"}"""
                .formatted(email, code, password, confirm));
    }

    private ResultActions changePassword(String token, String current, String password, String confirm)
            throws Exception {
        return postJson("/api/v1/auth/change-password", token, """
                {"currentPassword":"%s","newPassword":"%s","newPasswordConfirm":"%s"}"""
                .formatted(current, password, confirm));
    }

    private String wrongCodeFor(String realCode) {
        return realCode.equals("000000") ? "111111" : "000000";
    }

    // ---------- login by emailed code ----------

    @Test
    void loginCodeLogsInAVerifiedUser() throws Exception {
        registerVerified("mbaweme", EMAIL);
        requestLoginCode("mbaweme").andExpect(status().isAccepted());
        String code = mail.lastLoginCodeFor(EMAIL);
        assertTrue(code.matches("\\d{6}"));

        String token = tokenOf(verifyLoginCode("MBAWEME", code)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.emailVerified").value(true)));
        me(token).andExpect(status().isOk()).andExpect(jsonPath("$.username").value("mbaweme"));
    }

    @Test
    void loginCodeWorksWithEmailAsIdentifierToo() throws Exception {
        registerVerified("mbaweme", EMAIL);
        requestLoginCode("M@Example.com").andExpect(status().isAccepted());
        verifyLoginCode("m@example.com", mail.lastLoginCodeFor(EMAIL)).andExpect(status().isOk());
    }

    @Test
    void unverifiedUserGetsNoLoginCode() throws Exception {
        registerUnverified("mbaweme", EMAIL);
        requestLoginCode("mbaweme").andExpect(status().isAccepted());
        assertNull(mail.lastLoginCodeFor(EMAIL));
    }

    @Test
    void unknownIdentifierLooksTheSame() throws Exception {
        requestLoginCode("nobody").andExpect(status().isAccepted());
        verifyLoginCode("nobody", "123456")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CODE_NOT_ACTIVE"));
    }

    @Test
    void wrongLoginCodesCountDownThenNullify() throws Exception {
        registerVerified("mbaweme", EMAIL);
        requestLoginCode("mbaweme");
        String real = mail.lastLoginCodeFor(EMAIL);
        String wrong = wrongCodeFor(real);

        verifyLoginCode("mbaweme", wrong)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_CODE"))
                .andExpect(jsonPath("$.attemptsRemaining").value(4));
        for (int i = 0; i < 3; i++) {
            verifyLoginCode("mbaweme", wrong).andExpect(jsonPath("$.code").value("INVALID_CODE"));
        }
        verifyLoginCode("mbaweme", wrong).andExpect(jsonPath("$.code").value("CODE_NOT_ACTIVE"));
        verifyLoginCode("mbaweme", real).andExpect(jsonPath("$.code").value("CODE_NOT_ACTIVE"));
    }

    @Test
    void loginCodeWorksWhilePasswordIsLockedAndClearsTheLockout() throws Exception {
        registerVerified("mbaweme", EMAIL);
        for (int i = 0; i < 5; i++) {
            login("mbaweme", "Wrong1234");
        }
        login("mbaweme", PASSWORD).andExpect(status().isTooManyRequests());

        requestLoginCode("mbaweme").andExpect(status().isAccepted());
        verifyLoginCode("mbaweme", mail.lastLoginCodeFor(EMAIL)).andExpect(status().isOk());

        assertEquals(0, jdbc.queryForObject("SELECT lockout_count FROM users", Integer.class));
        login("mbaweme", PASSWORD).andExpect(status().isOk());
    }

    @Test
    void loginCodeIsSingleUse() throws Exception {
        registerVerified("mbaweme", EMAIL);
        requestLoginCode("mbaweme");
        String code = mail.lastLoginCodeFor(EMAIL);
        verifyLoginCode("mbaweme", code).andExpect(status().isOk());
        verifyLoginCode("mbaweme", code)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CODE_NOT_ACTIVE"));
    }

    @Test
    void requestsInsideTheCooldownSendNothingNew() throws Exception {
        registerVerified("mbaweme", EMAIL);
        requestLoginCode("mbaweme").andExpect(status().isAccepted());
        requestLoginCode("mbaweme").andExpect(status().isAccepted());
        assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM auth_codes", Integer.class));
    }

    // ---------- forgot password ----------

    @Test
    void passwordResetChangesPasswordAndEndsAllSessions() throws Exception {
        registerVerified("mbaweme", EMAIL);
        String oldSession = loginToken("mbaweme");

        requestReset(EMAIL).andExpect(status().isAccepted());
        String code = mail.lastResetCodeFor(EMAIL);
        confirmReset(EMAIL, code, NEW_PASSWORD, NEW_PASSWORD).andExpect(status().isOk());

        assertTrue(mail.passwordChangedNoticeSent(EMAIL));
        login("mbaweme", PASSWORD).andExpect(status().isUnauthorized());
        login("mbaweme", NEW_PASSWORD).andExpect(status().isOk());
        me(oldSession).andExpect(status().isUnauthorized());
    }

    @Test
    void resetClearsAPasswordLockout() throws Exception {
        registerVerified("mbaweme", EMAIL);
        for (int i = 0; i < 5; i++) {
            login("mbaweme", "Wrong1234");
        }
        requestReset(EMAIL);
        confirmReset(EMAIL, mail.lastResetCodeFor(EMAIL), NEW_PASSWORD, NEW_PASSWORD).andExpect(status().isOk());
        login("mbaweme", NEW_PASSWORD).andExpect(status().isOk());
    }

    @Test
    void mismatchedConfirmationDoesNotBurnTheCode() throws Exception {
        registerVerified("mbaweme", EMAIL);
        requestReset(EMAIL);
        String code = mail.lastResetCodeFor(EMAIL);

        confirmReset(EMAIL, code, NEW_PASSWORD, "Different123")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("newPasswordConfirm"));
        confirmReset(EMAIL, code, NEW_PASSWORD, NEW_PASSWORD).andExpect(status().isOk());
    }

    @Test
    void resetWithWrongCodeCountsDown() throws Exception {
        registerVerified("mbaweme", EMAIL);
        requestReset(EMAIL);
        String wrong = wrongCodeFor(mail.lastResetCodeFor(EMAIL));
        confirmReset(EMAIL, wrong, NEW_PASSWORD, NEW_PASSWORD)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_CODE"))
                .andExpect(jsonPath("$.attemptsRemaining").value(4));
    }

    @Test
    void aLoginCodeCannotResetAPassword() throws Exception {
        registerVerified("mbaweme", EMAIL);
        requestLoginCode("mbaweme");
        confirmReset(EMAIL, mail.lastLoginCodeFor(EMAIL), NEW_PASSWORD, NEW_PASSWORD)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CODE_NOT_ACTIVE"));
        login("mbaweme", PASSWORD).andExpect(status().isOk());
    }

    @Test
    void resetRequestForUnknownOrUnverifiedEmailLooksTheSame() throws Exception {
        requestReset("nobody@example.com").andExpect(status().isAccepted());
        registerUnverified("mbaweme", EMAIL);
        requestReset(EMAIL).andExpect(status().isAccepted());
        assertNull(mail.lastResetCodeFor(EMAIL));
    }

    // ---------- change password ----------

    @Test
    void changePasswordKeepsThisSessionAndEndsTheOthers() throws Exception {
        registerVerified("mbaweme", EMAIL);
        String phone = loginToken("mbaweme");
        String laptop = loginToken("mbaweme");

        changePassword(phone, PASSWORD, NEW_PASSWORD, NEW_PASSWORD).andExpect(status().isOk());

        me(phone).andExpect(status().isOk());
        me(laptop).andExpect(status().isUnauthorized());
        assertTrue(mail.passwordChangedNoticeSent(EMAIL));
        login("mbaweme", PASSWORD).andExpect(status().isUnauthorized());
        login("mbaweme", NEW_PASSWORD).andExpect(status().isOk());
    }

    @Test
    void changePasswordNeedsTheCorrectCurrentPassword() throws Exception {
        registerVerified("mbaweme", EMAIL);
        String token = loginToken("mbaweme");
        changePassword(token, "Wrong1234", NEW_PASSWORD, NEW_PASSWORD)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("WRONG_PASSWORD"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("currentPassword"));
        login("mbaweme", PASSWORD).andExpect(status().isOk());
    }

    @Test
    void changePasswordRequiresLogin() throws Exception {
        postJson("/api/v1/auth/change-password", """
                {"currentPassword":"%s","newPassword":"%s","newPasswordConfirm":"%s"}"""
                .formatted(PASSWORD, NEW_PASSWORD, NEW_PASSWORD))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void weakNewPasswordIsRejected() throws Exception {
        registerVerified("mbaweme", EMAIL);
        String token = loginToken("mbaweme");
        changePassword(token, PASSWORD, "short", "short")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[?(@.field=='newPassword')]").exists());
    }
}

