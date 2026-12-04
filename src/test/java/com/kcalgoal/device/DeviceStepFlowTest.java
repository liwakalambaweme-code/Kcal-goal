package com.kcalgoal.device;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.kcalgoal.testsupport.ApiTestBase;
import org.junit.jupiter.api.Test;

class DeviceStepFlowTest extends ApiTestBase {

    private String device(String token, String name) throws Exception {
        return JsonPath.read(body(post("/api/v1/devices", token,
                "{\"name\":\"" + name + "\",\"platform\":\"IOS\"}").andExpect(status().isCreated())), "$.id");
    }

    private void steps(String token, String deviceId, int count) throws Exception {
        post("/api/v1/steps", token, "{\"deviceId\":\"" + deviceId + "\",\"steps\":" + count + "}").andExpect(status().isOk());
    }

    @Test
    void stepEndpointsNeedLogin() throws Exception {
        get("/api/v1/devices", null).andExpect(status().isUnauthorized());
        get("/api/v1/steps", "bad-token").andExpect(status().isUnauthorized());
    }

    @Test
    void theFirstDeviceIsPrimaryAndOnlyItsStepsCount() throws Exception {
        String token = signUp("walker1");
        String phone = device(token, "iPhone 13");
        String ipad = device(token, "iPad");
        get("/api/v1/devices", token).andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].primary").value(true))
                .andExpect(jsonPath("$[1].primary").value(false));

        post("/api/v1/steps", token, "{\"deviceId\":\"" + phone + "\",\"steps\":8000}").andExpect(status().isOk())
                .andExpect(jsonPath("$.counted").value(true));
        post("/api/v1/steps", token, "{\"deviceId\":\"" + ipad + "\",\"steps\":7000}").andExpect(status().isOk())
                .andExpect(jsonPath("$.counted").value(false));

        String day = body(get("/api/v1/steps", token).andExpect(status().isOk()).andExpect(jsonPath("$.steps").value(8000)));
        assertTrue(num(day, "$.distanceKm") > 0);
        assertTrue(num(day, "$.walkingKcal") > 0);
        assertEquals(true, JsonPath.read(day, "$.usedDefaultBody"));

        // a newer report from the same device replaces the earlier one (the day's total, not an addition)
        steps(token, phone, 9000);
        get("/api/v1/steps", token).andExpect(jsonPath("$.steps").value(9000));

        // switching the primary device switches whose steps count
        put("/api/v1/devices/" + ipad + "/primary", token, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.primary").value(true));
        get("/api/v1/steps", token).andExpect(jsonPath("$.steps").value(7000));
        get("/api/v1/steps/history?days=7", token).andExpect(jsonPath("$.entries", hasSize(1)))
                .andExpect(jsonPath("$.entries[0].steps").value(7000));
    }

    @Test
    void stepCountsAreChecked() throws Exception {
        String token = signUp("walker2");
        String phone = device(token, "iPhone");
        String base = "{\"deviceId\":\"" + phone + "\",";
        post("/api/v1/steps", token, base + "\"steps\":-1}").andExpect(status().isBadRequest());
        post("/api/v1/steps", token, base + "\"steps\":150000}").andExpect(status().isBadRequest());
        post("/api/v1/steps", token, base + "\"steps\":70000}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFIRMATION_REQUIRED"));
        post("/api/v1/steps", token, base + "\"steps\":70000,\"confirmUnusual\":true}").andExpect(status().isOk());
        post("/api/v1/steps", token, base + "\"steps\":1000,\"date\":\"2999-01-01\"}").andExpect(status().isBadRequest());
        get("/api/v1/steps/history?days=0", token).andExpect(status().isBadRequest());
    }

    @Test
    void devicesArePrivateLimitedAndReplaceable() throws Exception {
        String a = signUp("walker3");
        String b = signUp("walker4");
        String first = device(a, "First");
        post("/api/v1/steps", b, "{\"deviceId\":\"" + first + "\",\"steps\":100}").andExpect(status().isNotFound());
        put("/api/v1/devices/" + first + "/primary", b, null).andExpect(status().isNotFound());
        delete("/api/v1/devices/" + first, b).andExpect(status().isNotFound());

        String second = device(a, "Second");
        // removing the primary promotes the other device
        delete("/api/v1/devices/" + first, a).andExpect(status().isNoContent());
        get("/api/v1/devices", a).andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].id").value(second))
                .andExpect(jsonPath("$[0].primary").value(true));

        for (int i = 0; i < 4; i++) {
            device(a, "Extra " + i);
        }
        post("/api/v1/devices", a, "{\"name\":\"Sixth\",\"platform\":\"ANDROID\"}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DEVICE_LIMIT"));
    }
}
