package com.kcalgoal.exercise;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.kcalgoal.testsupport.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ExerciseFlowTest extends ApiTestBase {

    @BeforeEach
    void cleanCustomExercises() {
        // custom exercises have no foreign key to users, so TRUNCATE users does not remove them
        jdbc.execute("DELETE FROM exercises WHERE owner_user_id IS NOT NULL");
    }

    @Test
    void exerciseEndpointsNeedLogin() throws Exception {
        get("/api/v1/exercises", null).andExpect(status().isUnauthorized());
        get("/api/v1/exercises/groups", "bad-token").andExpect(status().isUnauthorized());
    }

    @Test
    void everyMuscleGroupHasExercises() throws Exception {
        String token = signUp("lifter1");
        get("/api/v1/exercises/groups", token).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(9)))
                .andExpect(jsonPath("$[?(@.exercises < 3)]", hasSize(0)));
    }

    @Test
    void exercisesCanBeFilteredAndSearched() throws Exception {
        String token = signUp("lifter2");
        get("/api/v1/exercises?muscleGroup=CHEST", token).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(5)))
                .andExpect(jsonPath("$[?(@.muscleGroup != 'CHEST')]", hasSize(0)));
        get("/api/v1/exercises?q=squat", token).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", hasItem("Barbell Back Squat")));
        get("/api/v1/exercises?q=squat&muscleGroup=CHEST", token).andExpect(jsonPath("$", hasSize(0)));
        get("/api/v1/exercises?q=zzzznothing", token).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void anExerciseShowsHowToDoIt() throws Exception {
        String token = signUp("lifter3");
        String id = JsonPath.read(body(get("/api/v1/exercises?q=bench", token)), "$[0].id");
        get("/api/v1/exercises/" + id, token).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Barbell Bench Press"))
                .andExpect(jsonPath("$.muscleGroup").value("CHEST"))
                .andExpect(jsonPath("$.secondaryGroups", hasItem("SHOULDERS")))
                .andExpect(jsonPath("$.instructions.length()", greaterThanOrEqualTo(3)))
                .andExpect(jsonPath("$.custom").value(false));
    }

    @Test
    void customExercisesArePrivateAndCatalogueOnesAreProtected() throws Exception {
        String a = signUp("custa");
        String b = signUp("custb");
        String id = JsonPath.read(body(post("/api/v1/exercises", a, """
                {"name":"Tyre flip","muscleGroup":"BACK","focus":"Whole back","secondaryGroups":["BACK","GLUTES"],
                 "equipment":"Tyre"}""").andExpect(status().isCreated())
                .andExpect(jsonPath("$.custom").value(true))
                // the main group is dropped from the secondary list
                .andExpect(jsonPath("$.secondaryGroups", hasSize(1)))), "$.id");

        get("/api/v1/exercises?q=tyre", a).andExpect(jsonPath("$", hasSize(1)));
        get("/api/v1/exercises?q=tyre", b).andExpect(jsonPath("$", hasSize(0)));
        get("/api/v1/exercises/" + id, b).andExpect(status().isNotFound());
        delete("/api/v1/exercises/" + id, b).andExpect(status().isNotFound());

        post("/api/v1/exercises", a, "{\"name\":\"\",\"muscleGroup\":\"BACK\"}").andExpect(status().isBadRequest());
        post("/api/v1/exercises", a, "{\"name\":\"No group\"}").andExpect(status().isBadRequest());

        String catalogueId = JsonPath.read(body(get("/api/v1/exercises?q=plank", a)), "$[0].id");
        delete("/api/v1/exercises/" + catalogueId, a).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CATALOGUE_EXERCISE"));
        delete("/api/v1/exercises/" + id, a).andExpect(status().isNoContent());
        get("/api/v1/exercises/" + id, a).andExpect(status().isNotFound());
    }
}
