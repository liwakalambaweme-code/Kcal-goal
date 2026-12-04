package com.kcalgoal.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.kcalgoal.testsupport.ApiTestBase;
import org.junit.jupiter.api.Test;

class EnergyFlowTest extends ApiTestBase {

    private static final String FULL_PROFILE = """
            {"dateOfBirth":"1995-06-15","sex":"MALE","height":{"value":180,"unit":"CM"},
             "weight":{"value":85,"unit":"KG"},"activityLevel":"MODERATE"}""";

    @Test
    void energyNeedsLoginAndAProfile() throws Exception {
        get("/api/v1/energy", null).andExpect(status().isUnauthorized());
        String token = signUp("energy1");
        get("/api/v1/energy", token).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("PROFILE_INCOMPLETE"));
    }

    @Test
    void restingWalkingAndWorkoutEnergyAddUpAgainstWhatWasEaten() throws Exception {
        String token = signUp("energy2");
        put("/api/v1/profile", token, FULL_PROFILE).andExpect(status().isOk());
        String deviceId = JsonPath.read(body(post("/api/v1/devices", token, "{\"name\":\"iPhone\",\"platform\":\"IOS\"}")), "$.id");
        post("/api/v1/steps", token, "{\"deviceId\":\"" + deviceId + "\",\"steps\":10000}").andExpect(status().isOk());
        String squat = JsonPath.read(body(get("/api/v1/exercises?q=squat", token)), "$[0].id");
        post("/api/v1/workouts/manual", token, """
                {"durationMinutes":60,"exercises":[{"exerciseId":"%s","weightKg":80,"reps":8,"sets":3}]}""".formatted(squat))
                .andExpect(status().isCreated());
        String nshima = JsonPath.read(body(get("/api/v1/foods?q=nshima", token)), "$[0].id");
        post("/api/v1/diary/entries", token, """
                {"foodId":"%s","meal":"LUNCH","servings":1}""".formatted(nshima)).andExpect(status().isCreated());

        String e = body(get("/api/v1/energy", token).andExpect(status().isOk()));
        double bmr = num(body(get("/api/v1/targets", token)), "$.targets.bmr");
        assertEquals(bmr, num(e, "$.restingKcal"), 0.5);
        // 10000 steps at 180 cm = 7.47 km; 0.5 kcal per kg per km at 85 kg = about 317 kcal
        assertEquals(7.47, num(e, "$.distanceKm"), 0.01);
        assertEquals(317.0, num(e, "$.walkingKcal"), 1.5);
        // 4 extra METs x 85 kg x 1 hour
        assertEquals(340.0, num(e, "$.workoutKcal"), 0.5);
        assertEquals(60.0, num(e, "$.workoutMinutes"), 0.5);
        assertEquals(num(e, "$.restingKcal") + num(e, "$.walkingKcal") + num(e, "$.workoutKcal"), num(e, "$.totalBurnedKcal"), 0.5);
        assertEquals(280.0, num(e, "$.consumedKcal"), 0.5);
        assertEquals(num(e, "$.consumedKcal") - num(e, "$.totalBurnedKcal"), num(e, "$.balanceKcal"), 0.5);
    }
}
