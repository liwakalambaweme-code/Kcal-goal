package com.kcalgoal.profile;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kcalgoal.testsupport.ApiTestBase;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class ProfileGoalsWeightFlowTest extends ApiTestBase {

    private static final String FULL_PROFILE = """
            {"dateOfBirth":"1995-06-15","sex":"MALE","height":{"value":180,"unit":"CM"},
             "weight":{"value":85,"unit":"KG"},"activityLevel":"MODERATE"}""";

    private static LocalDate today() {
        return LocalDate.now(ZoneId.of("Africa/Lusaka"));
    }

    @Test
    void protectedEndpointsNeedLogin() throws Exception {
        get("/api/v1/profile", null).andExpect(status().isUnauthorized());
        get("/api/v1/targets", "not-a-real-token").andExpect(status().isUnauthorized());
    }

    @Test
    void newProfileIsEmptyAndListsWhatIsMissing() throws Exception {
        String token = signUp("emptyone");
        get("/api/v1/profile", token).andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("emptyone"))
                .andExpect(jsonPath("$.readyForTargets").value(false))
                .andExpect(jsonPath("$.missingForTargets", hasSize(5)));
        get("/api/v1/targets", token).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INCOMPLETE"));
    }

    @Test
    void skippingOnboardingIsAllowed() throws Exception {
        String token = signUp("skipper");
        put("/api/v1/profile", token, "{\"onboardingStatus\":\"SKIPPED\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.onboardingStatus").value("SKIPPED"));
    }

    @Test
    void completeProfileGivesTargets() throws Exception {
        String token = signUp("completer");
        put("/api/v1/profile", token, FULL_PROFILE).andExpect(status().isOk())
                .andExpect(jsonPath("$.readyForTargets").value(true))
                .andExpect(jsonPath("$.ageBand").value("ADULT"));
        String t = body(get("/api/v1/targets", token).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("READY")));
        assertEquals(true, num(t, "$.targets.kcal") > 1500);
        assertEquals(true, num(t, "$.targets.proteinG") > 50);
    }

    @Test
    void heightCanBeTypedInFeetAndInches() throws Exception {
        String token = signUp("feetman");
        put("/api/v1/profile", token, "{\"height\":{\"feet\":5,\"inches\":10}}").andExpect(status().isOk());
        String p = body(get("/api/v1/profile", token));
        assertEquals(177.8, num(p, "$.height.cm"), 0.05);
        assertEquals(5, num(p, "$.height.feet"), 0.01);
    }

    @Test
    void poundsAreConvertedToKilograms() throws Exception {
        String token = signUp("poundsman");
        put("/api/v1/profile", token, "{\"weight\":{\"value\":150,\"unit\":\"LB\"}}").andExpect(status().isOk());
        assertEquals(68.04, num(body(get("/api/v1/profile", token)), "$.weight.kg"), 0.01);
    }

    @Test
    void unusualWeightAsksForConfirmationAndCanBeConfirmed() throws Exception {
        String token = signUp("heavyone");
        put("/api/v1/profile", token, "{\"height\":{\"feet\":5,\"inches\":10}}").andExpect(status().isOk());
        put("/api/v1/profile", token, "{\"weight\":{\"value\":210,\"unit\":\"KG\"}}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFIRMATION_REQUIRED"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("weight"));
        get("/api/v1/weights/latest", token).andExpect(status().isNotFound());
        put("/api/v1/profile", token, "{\"weight\":{\"value\":210,\"unit\":\"KG\"},\"confirmUnusual\":true}")
                .andExpect(status().isOk());
        assertEquals(210, num(body(get("/api/v1/weights/latest", token)), "$.weightKg"), 0.01);
    }

    @Test
    void absurdHeightNeedsConfirmationButImpossibleOnesAreRejected() throws Exception {
        String token = signUp("tallone");
        put("/api/v1/profile", token, "{\"height\":{\"value\":18,\"unit\":\"FT\"}}")
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CONFIRMATION_REQUIRED"));
        put("/api/v1/profile", token, "{\"height\":{\"value\":18,\"unit\":\"FT\"},\"confirmUnusual\":true}")
                .andExpect(status().isOk());
        put("/api/v1/profile", token, "{\"height\":{\"value\":2000,\"unit\":\"CM\"},\"confirmUnusual\":true}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void underThirteenAccountIsClosed() throws Exception {
        String token = signUp("littlekid");
        put("/api/v1/profile", token, "{\"age\":10}").andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("UNDER_MINIMUM_AGE"));
        get("/api/v1/profile", token).andExpect(status().isUnauthorized());
        assertEquals("PENDING_DELETION", jdbc.queryForObject("SELECT status FROM users WHERE username = 'littlekid'", String.class));
    }

    @Test
    void teenCannotChooseWeightLoss() throws Exception {
        String token = signUp("teenager");
        put("/api/v1/profile", token, "{\"age\":16}").andExpect(status().isOk())
                .andExpect(jsonPath("$.ageBand").value("TEEN"));
        put("/api/v1/goals/current", token, "{\"weightObjective\":\"LOSE_WEIGHT\"}").andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("GOAL_NOT_AVAILABLE_FOR_AGE"));
        put("/api/v1/goals/current", token, "{\"weightObjective\":\"MAINTAIN_WEIGHT\"}").andExpect(status().isOk());
    }

    @Test
    void leanPersonCannotChooseWeightLoss() throws Exception {
        String token = signUp("leanone");
        put("/api/v1/profile", token, """
                {"height":{"value":180,"unit":"CM"},"weight":{"value":55,"unit":"KG"}}""").andExpect(status().isOk());
        put("/api/v1/goals/current", token, "{\"weightObjective\":\"LOSE_WEIGHT\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("GOAL_NOT_SUITABLE"));
    }

    @Test
    void goalsCombineWeightAndMuscleObjectivesAndKeepHistory() throws Exception {
        String token = signUp("goalgetter");
        put("/api/v1/profile", token, FULL_PROFILE).andExpect(status().isOk());
        get("/api/v1/goals/current", token).andExpect(jsonPath("$.hasGoal").value(false));
        put("/api/v1/goals/current", token, """
                {"weightObjective":"LOSE_WEIGHT","muscleFocus":["CHEST","BACK"],"targetWeight":{"value":78,"unit":"KG"}}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.buildMuscle").value(true))
                .andExpect(jsonPath("$.muscleFocus", hasSize(2)))
                .andExpect(jsonPath("$.startWeightKg").value(85.0));
        put("/api/v1/goals/current", token, "{\"buildMuscle\":true}").andExpect(status().isOk());
        get("/api/v1/goals/history", token).andExpect(jsonPath("$", hasSize(2)));
        put("/api/v1/goals/current", token, "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("GOAL_REQUIRED"));
        put("/api/v1/goals/current", token, """
                {"weightObjective":"LOSE_WEIGHT","targetWeight":{"value":90,"unit":"KG"}}""")
                .andExpect(status().isBadRequest());
        delete("/api/v1/goals/current", token).andExpect(status().isNoContent());
        get("/api/v1/goals/current", token).andExpect(jsonPath("$.hasGoal").value(false));
    }

    @Test
    void goalChangesTheCalorieTarget() throws Exception {
        String token = signUp("calorieguy");
        put("/api/v1/profile", token, FULL_PROFILE).andExpect(status().isOk());
        double maintain = num(body(get("/api/v1/targets", token)), "$.targets.kcal");
        put("/api/v1/goals/current", token, "{\"weightObjective\":\"LOSE_WEIGHT\"}").andExpect(status().isOk());
        double losing = num(body(get("/api/v1/targets", token)), "$.targets.kcal");
        assertEquals(true, losing < maintain - 300);
    }

    @Test
    void manualCalorieTargetHasSafeLimits() throws Exception {
        String token = signUp("manualone");
        put("/api/v1/profile", token, FULL_PROFILE).andExpect(status().isOk());
        put("/api/v1/targets/calories", token, "{\"kcal\":900}").andExpect(status().isBadRequest());
        put("/api/v1/targets/calories", token, "{\"kcal\":2200}").andExpect(status().isOk())
                .andExpect(jsonPath("$.targets.kcal").value(2200)).andExpect(jsonPath("$.targets.manual").value(true));
        delete("/api/v1/targets/calories", token).andExpect(status().isNoContent());
        get("/api/v1/targets", token).andExpect(jsonPath("$.targets.manual").value(false));
    }

    @Test
    void achievementsComeOnlyFromRecordedWeights() throws Exception {
        String token = signUp("achiever");
        put("/api/v1/profile", token, FULL_PROFILE).andExpect(status().isOk());
        put("/api/v1/goals/current", token, """
                {"weightObjective":"LOSE_WEIGHT","targetWeight":{"value":75,"unit":"KG"}}""").andExpect(status().isOk());
        get("/api/v1/achievements", token).andExpect(jsonPath("$", hasSize(0)));

        post("/api/v1/weights", token, "{\"weight\":{\"value\":83.9,\"unit\":\"KG\"}}").andExpect(status().isOk())
                .andExpect(jsonPath("$.newAchievements", hasSize(1)))
                .andExpect(jsonPath("$.newAchievements[0].type").value("LOSS_MILESTONE"));
        post("/api/v1/weights", token, "{\"weight\":{\"value\":79.8,\"unit\":\"KG\"}}").andExpect(status().isOk())
                .andExpect(jsonPath("$.newAchievements", hasSize(2)));
        get("/api/v1/achievements", token).andExpect(jsonPath("$", hasSize(3)));
        post("/api/v1/weights", token, "{\"weight\":{\"value\":74.9,\"unit\":\"KG\"}}").andExpect(status().isOk())
                .andExpect(jsonPath("$.newAchievements", hasSize(2)));
        get("/api/v1/goals/current", token).andExpect(jsonPath("$.hasGoal").value(false));
        get("/api/v1/goals/history", token).andExpect(jsonPath("$[0].status").value("ACHIEVED"));
    }

    @Test
    void weightHistoryProgressAndRapidChangeWarning() throws Exception {
        String token = signUp("weigher");
        String yesterday = today().minusDays(1).toString();
        post("/api/v1/weights", token, "{\"weight\":{\"value\":80,\"unit\":\"KG\"},\"date\":\"" + yesterday + "\"}")
                .andExpect(status().isOk());
        post("/api/v1/weights", token, "{\"weight\":{\"value\":74,\"unit\":\"KG\"}}")
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CONFIRMATION_REQUIRED"));
        post("/api/v1/weights", token, "{\"weight\":{\"value\":74,\"unit\":\"KG\"},\"confirmUnusual\":true}")
                .andExpect(status().isOk());
        post("/api/v1/weights", token, "{\"weight\":{\"value\":74,\"unit\":\"KG\"},\"date\":\"" + today().plusDays(1) + "\"}")
                .andExpect(status().isBadRequest());
        get("/api/v1/weights", token).andExpect(jsonPath("$", hasSize(2)));
        String progress = body(get("/api/v1/weights/progress", token).andExpect(jsonPath("$.entryCount").value(2)));
        assertEquals(-6.0, num(progress, "$.changeKg"), 0.01);
        String id = com.jayway.jsonpath.JsonPath.read(body(get("/api/v1/weights/latest", token)), "$.id");
        delete("/api/v1/weights/" + id, token).andExpect(status().isNoContent());
        get("/api/v1/weights", token).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void oneUserCannotDeleteAnothersWeight() throws Exception {
        String a = signUp("usera");
        String b = signUp("userb");
        post("/api/v1/weights", a, "{\"weight\":{\"value\":70,\"unit\":\"KG\"}}").andExpect(status().isOk());
        String id = com.jayway.jsonpath.JsonPath.read(body(get("/api/v1/weights/latest", a)), "$.id");
        delete("/api/v1/weights/" + id, b).andExpect(status().isNotFound());
    }
}