package com.kcalgoal.sleep;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.kcalgoal.testsupport.ApiTestBase;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class SleepFlowTest extends ApiTestBase {

    private static String ago(Duration d) {
        return Instant.now().minus(d).toString();
    }

    @Test
    void sleepNeedsLogin() throws Exception {
        get("/api/v1/sleep", null).andExpect(status().isUnauthorized());
    }

    @Test
    void goingToBedThenWakingUpRecordsTheNight() throws Exception {
        String token = signUp("sleeper1");
        post("/api/v1/sleep", token, "{\"bedtime\":\"" + ago(Duration.ofHours(8)) + "\"}").andExpect(status().isCreated())
                .andExpect(jsonPath("$.wakeTime").isEmpty());
        // only one unfinished night at a time
        post("/api/v1/sleep", token, "{\"bedtime\":\"" + ago(Duration.ofHours(1)) + "\"}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SLEEP_ALREADY_OPEN"));

        String woke = body(post("/api/v1/sleep/wake", token, "{\"inferredFromPhonePickup\":true}").andExpect(status().isOk())
                .andExpect(jsonPath("$.wakeSource").value("INFERRED")));
        double minutes = num(woke, "$.durationMinutes");
        assertTrue(minutes >= 479 && minutes <= 482, "minutes was " + minutes);
        post("/api/v1/sleep/wake", token, null).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NO_OPEN_SLEEP"));

        // a night typed in whole
        post("/api/v1/sleep", token, "{\"bedtime\":\"" + ago(Duration.ofHours(30)) + "\",\"wakeTime\":\"" + ago(Duration.ofHours(22)) + "\"}")
                .andExpect(status().isCreated()).andExpect(jsonPath("$.wakeSource").value("MANUAL"));

        String summary = body(get("/api/v1/sleep?days=7", token).andExpect(status().isOk()).andExpect(jsonPath("$.nights").value(2)));
        double average = num(summary, "$.averageMinutes");
        assertTrue(average >= 479 && average <= 481, "average was " + average);
        String id = JsonPath.read(summary, "$.entries[0].id");
        delete("/api/v1/sleep/" + id, token).andExpect(status().isNoContent());
        get("/api/v1/sleep", token).andExpect(jsonPath("$.nights").value(1));
    }

    @Test
    void impossibleTimesAreRefused() throws Exception {
        String token = signUp("sleeper2");
        post("/api/v1/sleep", token, "{\"bedtime\":\"" + Instant.now().plus(Duration.ofHours(3)) + "\"}").andExpect(status().isBadRequest());
        post("/api/v1/sleep", token, "{\"bedtime\":\"" + ago(Duration.ofHours(5)) + "\",\"wakeTime\":\"" + ago(Duration.ofHours(6)) + "\"}")
                .andExpect(status().isBadRequest());
        post("/api/v1/sleep", token, "{\"bedtime\":\"" + ago(Duration.ofHours(40)) + "\",\"wakeTime\":\"" + ago(Duration.ofHours(10)) + "\"}")
                .andExpect(status().isBadRequest());
        post("/api/v1/sleep", token, "{}").andExpect(status().isBadRequest());
        get("/api/v1/sleep?days=0", token).andExpect(status().isBadRequest());
    }

    @Test
    void sleepIsPrivate() throws Exception {
        String a = signUp("sleeper3");
        String b = signUp("sleeper4");
        String id = JsonPath.read(body(post("/api/v1/sleep", a, "{\"bedtime\":\"" + ago(Duration.ofHours(9))
                + "\",\"wakeTime\":\"" + ago(Duration.ofHours(1)) + "\"}")), "$.id");
        delete("/api/v1/sleep/" + id, b).andExpect(status().isNotFound());
        get("/api/v1/sleep", b).andExpect(jsonPath("$.nights").value(0));
    }
}
