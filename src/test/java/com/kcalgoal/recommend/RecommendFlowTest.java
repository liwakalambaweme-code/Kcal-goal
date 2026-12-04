package com.kcalgoal.recommend;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.kcalgoal.testsupport.ApiTestBase;
import org.junit.jupiter.api.Test;

class RecommendFlowTest extends ApiTestBase {

    private static final String FULL_PROFILE = """
            {"dateOfBirth":"1995-06-15","sex":"MALE","height":{"value":180,"unit":"CM"},
             "weight":{"value":85,"unit":"KG"},"activityLevel":"MODERATE"}""";

    @Test
    void recommendationsNeedLoginAndAProfile() throws Exception {
        get("/api/v1/recommendations/meals?meal=LUNCH", null).andExpect(status().isUnauthorized());
        String token = signUp("hungry1");
        get("/api/v1/recommendations/meals?meal=LUNCH", token).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PROFILE_INCOMPLETE"));
    }

    @Test
    void aLunchSuggestionFitsTheMealBudget() throws Exception {
        String token = signUp("hungry2");
        put("/api/v1/profile", token, FULL_PROFILE).andExpect(status().isOk());

        String r = body(get("/api/v1/recommendations/meals?meal=LUNCH", token).andExpect(status().isOk())
                .andExpect(jsonPath("$.meal").value("LUNCH"))
                .andExpect(jsonPath("$.goalStyle").value("MAINTAIN"))
                .andExpect(jsonPath("$.items.length()", greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.items[0].role").value("PROTEIN"))
                .andExpect(jsonPath("$.items[1].role").value("CARB"))
                .andExpect(jsonPath("$.items[0].alternatives.length()", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.items[?(@.item.reason =~ /.*muscle.*/)]", hasSize(0)))
                .andExpect(jsonPath("$.items[?(@.item.name == 'Sugar')]", hasSize(0)))
                .andExpect(jsonPath("$.items[?(@.item.name == 'Soft drink')]", hasSize(0))));
        double budget = num(r, "$.budgetKcal");
        double total = num(r, "$.total.kcal");
        assertTrue(budget > 500, "budget was " + budget);
        assertTrue(total > budget * 0.75 && total < budget * 1.25, "total " + total + " vs budget " + budget);
    }

    @Test
    void theGoalIsUsed() throws Exception {
        String token = signUp("hungry3");
        put("/api/v1/profile", token, FULL_PROFILE).andExpect(status().isOk());
        put("/api/v1/goals/current", token, "{\"weightObjective\":\"LOSE_WEIGHT\"}").andExpect(status().isOk());
        get("/api/v1/recommendations/meals?meal=DINNER", token).andExpect(status().isOk())
                .andExpect(jsonPath("$.goalStyle").value("LOSE"))
                .andExpect(jsonPath("$.items", hasSize(3)));
    }

    @Test
    void aMealAlreadyLoggedIsTakenIntoAccount() throws Exception {
        String token = signUp("hungry4");
        put("/api/v1/profile", token, FULL_PROFILE).andExpect(status().isOk());
        String nshima = JsonPath.read(body(get("/api/v1/foods?q=nshima", token)), "$[0].id");
        // 4 plates of nshima = 1120 kcal, more than a whole lunch
        post("/api/v1/diary/entries", token, """
                {"foodId":"%s","meal":"LUNCH","servings":4}""".formatted(nshima)).andExpect(status().isCreated());
        get("/api/v1/recommendations/meals?meal=LUNCH", token).andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(0)))
                .andExpect(jsonPath("$.message").value(containsString("already logged enough")));
        // dinner is still open
        get("/api/v1/recommendations/meals?meal=DINNER", token).andExpect(jsonPath("$.items.length()", greaterThanOrEqualTo(2)));
    }
}
