package com.kcalgoal.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kcalgoal.testsupport.ApiTestBase;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class AccountDeletionFlowTest extends ApiTestBase {

    @Autowired AccountPurger purger;

    private int count(String sql) {
        Integer n = jdbc.queryForObject(sql, Integer.class);
        return n == null ? 0 : n;
    }

    private void login(String username, int expectedStatus) throws Exception {
        post("/api/v1/auth/login", null, "{\"identifier\":\"" + username + "\",\"password\":\"" + PASSWORD + "\"}")
                .andExpect(status().is(expectedStatus));
    }

    @Test
    void deletionNeedsLoginAndThePassword() throws Exception {
        post("/api/v1/account/deletion", null, "{\"password\":\"x\"}").andExpect(status().isUnauthorized());
        String token = signUp("leaver1");
        post("/api/v1/account/deletion", token, "{\"password\":\"WrongPass1\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("WRONG_PASSWORD"));
        post("/api/v1/account/deletion", token, null).andExpect(status().isBadRequest());
        get("/api/v1/auth/me", token).andExpect(status().isOk());
    }

    @Test
    void aClosedAccountComesBackWhenThePersonLogsInWithinThirtyDays() throws Exception {
        String token = signUp("leaver2");
        post("/api/v1/account/deletion", token, "{\"password\":\"" + PASSWORD + "\"}").andExpect(status().isOk());
        // every session ended at once
        get("/api/v1/auth/me", token).andExpect(status().isUnauthorized());
        post("/api/v1/account/deletion", token, "{\"password\":\"" + PASSWORD + "\"}").andExpect(status().isUnauthorized());

        // logging in again inside the waiting time brings the account back
        login("leaver2", 200);
        assertEquals(0, count("SELECT count(*) FROM users WHERE status = 'PENDING_DELETION'"));
    }

    @Test
    void afterThirtyDaysEverythingIsErased() throws Exception {
        String token = signUp("leaver3");
        post("/api/v1/foods", token, """
                {"name":"Mum's stew","kind":"FOOD","servingLabel":"1 bowl","servingGrams":300,"kcal":250,"proteinG":15,"carbsG":20,"fatG":10}""")
                .andExpect(status().isCreated());
        post("/api/v1/exercises", token, "{\"name\":\"Tyre flip\",\"muscleGroup\":\"BACK\"}").andExpect(status().isCreated());
        post("/api/v1/account/deletion", token, "{\"password\":\"" + PASSWORD + "\"}").andExpect(status().isOk());

        // not yet old enough: the purge leaves it alone
        assertEquals(0, purger.runOnce(Instant.now()).requestedDeletions());
        assertEquals(1, count("SELECT count(*) FROM users"));

        // 31 days later the grace period is over: login is refused and the purge erases everything
        jdbc.update("UPDATE users SET deletion_requested_at = ?", java.sql.Timestamp.from(Instant.now().minus(Duration.ofDays(31))));
        login("leaver3", 401);
        assertEquals(1, purger.runOnce(Instant.now()).requestedDeletions());
        assertEquals(0, count("SELECT count(*) FROM users"));
        assertEquals(0, count("SELECT count(*) FROM foods WHERE name = 'Mum''s stew'"));
        assertEquals(0, count("SELECT count(*) FROM exercises WHERE owner_user_id IS NOT NULL"));
    }

    @Test
    void accountsThatNeverVerifiedTheirEmailAreCleanedOut() throws Exception {
        post("/api/v1/auth/register", null, """
                {"username":"ghost1","email":"ghost1@example.com","password":"%s","passwordConfirm":"%s","termsAccepted":true}"""
                .formatted(PASSWORD, PASSWORD)).andExpect(status().isCreated());
        signUp("keeper1");
        assertEquals(0, purger.runOnce(Instant.now()).unverifiedAccounts());   // too new

        jdbc.update("UPDATE users SET created_at = ? WHERE username = 'ghost1'", java.sql.Timestamp.from(Instant.now().minus(Duration.ofDays(20))));
        jdbc.update("UPDATE users SET created_at = ? WHERE username = 'keeper1'", java.sql.Timestamp.from(Instant.now().minus(Duration.ofDays(20))));
        assertEquals(1, purger.runOnce(Instant.now()).unverifiedAccounts());
        assertEquals(0, count("SELECT count(*) FROM users WHERE username = 'ghost1'"));
        // the verified account is untouched, however old
        assertEquals(1, count("SELECT count(*) FROM users WHERE username = 'keeper1'"));
    }
}
