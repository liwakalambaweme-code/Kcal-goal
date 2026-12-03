package com.kcalgoal.diary;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.kcalgoal.testsupport.ApiTestBase;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class FoodDiaryFlowTest extends ApiTestBase {

    private static final String FULL_PROFILE = """
            {"dateOfBirth":"1995-06-15","sex":"MALE","height":{"value":180,"unit":"CM"},
             "weight":{"value":85,"unit":"KG"},"activityLevel":"MODERATE"}""";

    private static LocalDate today() {
        return LocalDate.now(ZoneId.of("Africa/Lusaka"));
    }

    /** Looks a catalogue food up by search text and returns its id. */
    private String foodId(String token, String text) throws Exception {
        return JsonPath.read(body(get("/api/v1/foods?q=" + text, token).andExpect(status().isOk())), "$[0].id");
    }

    private String log(String token, String foodId, String meal, String servings) throws Exception {
        String res = body(post("/api/v1/diary/entries", token, """
                {"foodId":"%s","meal":"%s","servings":%s}""".formatted(foodId, meal, servings)).andExpect(status().isCreated()));
        return JsonPath.read(res, "$.id");
    }

    @Test
    void foodEndpointsNeedLogin() throws Exception {
        get("/api/v1/foods?q=egg", null).andExpect(status().isUnauthorized());
        get("/api/v1/diary", null).andExpect(status().isUnauthorized());
        post("/api/v1/water", "bad-token", "{\"ml\":250}").andExpect(status().isUnauthorized());
    }

    @Test
    void catalogueHasLocalFoodsAndSupplements() throws Exception {
        String token = signUp("searcher");
        get("/api/v1/foods?q=nshima", token).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Nshima (cooked maize meal)"))
                .andExpect(jsonPath("$[0].custom").value(false));
        get("/api/v1/foods?kind=SUPPLEMENT", token).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(5)))
                .andExpect(jsonPath("$[0].kind").value("SUPPLEMENT"));
        get("/api/v1/foods?q=whey&kind=FOOD", token).andExpect(jsonPath("$", hasSize(0)));
        get("/api/v1/foods?q=zzzznothing", token).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void customFoodsArePrivateAndChecked() throws Exception {
        String a = signUp("cookera");
        String b = signUp("cookerb");
        String ok = """
                {"name":"Mum's stew","servingLabel":"1 bowl","kcal":320,"proteinG":25,"carbsG":20,"fatG":15}""";
        String id = JsonPath.read(body(post("/api/v1/foods", a, ok).andExpect(status().isCreated())
                .andExpect(jsonPath("$.custom").value(true))), "$.id");
        get("/api/v1/foods?q=stew", a).andExpect(jsonPath("$", hasSize(1)));
        get("/api/v1/foods?q=stew", b).andExpect(jsonPath("$", hasSize(0)));
        get("/api/v1/foods/" + id, b).andExpect(status().isNotFound());
        get("/api/v1/foods/mine", a).andExpect(jsonPath("$", hasSize(1)));

        // calories that do not match the macros: asks first, accepts when confirmed
        String odd = """
                {"name":"Mystery bar","servingLabel":"1 bar","kcal":600,"proteinG":5,"carbsG":10,"fatG":2%s}""";
        post("/api/v1/foods", a, odd.formatted("")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFIRMATION_REQUIRED"));
        post("/api/v1/foods", a, odd.formatted(",\"confirmUnusual\":true")).andExpect(status().isCreated());
        // impossible numbers are refused outright
        post("/api/v1/foods", a, """
                {"name":"Fantasy","servingLabel":"1","kcal":9000,"proteinG":1,"carbsG":1,"fatG":1,"confirmUnusual":true}""")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        post("/api/v1/foods", a, "{\"name\":\"\",\"servingLabel\":\"1\",\"kcal\":1,\"proteinG\":0,\"carbsG\":0,\"fatG\":0}")
                .andExpect(status().isBadRequest());

        delete("/api/v1/foods/" + id, b).andExpect(status().isNotFound());
        delete("/api/v1/foods/" + id, a).andExpect(status().isNoContent());
        delete("/api/v1/foods/" + foodId(a, "egg"), a).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CATALOGUE_FOOD"));
    }

    @Test
    void loggingFoodBuildsTheDay() throws Exception {
        String token = signUp("eater");
        String egg = foodId(token, "egg");
        String whey = foodId(token, "whey");
        String eggEntry = log(token, egg, "BREAKFAST", "2");
        log(token, whey, "SNACK", "1.5");

        String day = body(get("/api/v1/diary", token).andExpect(status().isOk())
                .andExpect(jsonPath("$.entries", hasSize(2)))
                .andExpect(jsonPath("$.meals", hasSize(4))));
        // egg 78 x 2 = 156.0 ; whey 120 x 1.5 = 180.0
        assertEquals(336.0, num(day, "$.totals.kcal"), 0.01);
        assertEquals(12.6 + 36.0, num(day, "$.totals.proteinG"), 0.01);
        assertEquals(156.0, num(day, "$.meals[0].totals.kcal"), 0.01);
        assertEquals(2, num(day, "$.entries[0].servings"), 0.001);

        put("/api/v1/diary/entries/" + eggEntry, token, "{\"servings\":3,\"meal\":\"LUNCH\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.meal").value("LUNCH")).andExpect(jsonPath("$.total.kcal").value(234.0));
        delete("/api/v1/diary/entries/" + eggEntry, token).andExpect(status().isNoContent());
        get("/api/v1/diary", token).andExpect(jsonPath("$.entries", hasSize(1)));
        // the egg entry was deleted, so only the whey is left among recently logged foods
        get("/api/v1/diary/recent-foods", token).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void entriesAreCheckedAndPrivate() throws Exception {
        String a = signUp("diarya");
        String b = signUp("diaryb");
        String egg = foodId(a, "egg");
        String entry = log(a, egg, "LUNCH", "1");

        String tooMany = """
                {"foodId":"%s","meal":"LUNCH","servings":%s}""";
        post("/api/v1/diary/entries", a, tooMany.formatted(egg, "12")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFIRMATION_REQUIRED"));
        post("/api/v1/diary/entries", a, """
                {"foodId":"%s","meal":"LUNCH","servings":12,"confirmUnusual":true}""".formatted(egg)).andExpect(status().isCreated());
        post("/api/v1/diary/entries", a, tooMany.formatted(egg, "0.01")).andExpect(status().isBadRequest());
        post("/api/v1/diary/entries", a, tooMany.formatted(egg, "500")).andExpect(status().isBadRequest());
        post("/api/v1/diary/entries", a, """
                {"foodId":"%s","meal":"LUNCH","servings":1,"date":"%s"}""".formatted(egg, today().plusDays(1)))
                .andExpect(status().isBadRequest());
        post("/api/v1/diary/entries", a, tooMany.formatted("00000000-0000-0000-0000-000000000000", "1"))
                .andExpect(status().isNotFound());

        get("/api/v1/diary", b).andExpect(jsonPath("$.entries", hasSize(0)));
        delete("/api/v1/diary/entries/" + entry, b).andExpect(status().isNotFound());
        put("/api/v1/diary/entries/" + entry, b, "{\"servings\":2}").andExpect(status().isNotFound());
    }

    @Test
    void pastDaysAreKeptSeparately() throws Exception {
        String token = signUp("historian");
        String egg = foodId(token, "egg");
        String yesterday = today().minusDays(1).toString();
        post("/api/v1/diary/entries", token, """
                {"foodId":"%s","meal":"DINNER","servings":1,"date":"%s"}""".formatted(egg, yesterday)).andExpect(status().isCreated());
        get("/api/v1/diary", token).andExpect(jsonPath("$.entries", hasSize(0)));
        get("/api/v1/diary?date=" + yesterday, token).andExpect(jsonPath("$.entries", hasSize(1)));
    }

    @Test
    void deletingACustomFoodKeepsTheDiary() throws Exception {
        String token = signUp("keeper");
        String id = JsonPath.read(body(post("/api/v1/foods", token, """
                {"name":"Gran's cake","servingLabel":"1 slice","kcal":300,"proteinG":4,"carbsG":40,"fatG":14}""")
                .andExpect(status().isCreated())), "$.id");
        log(token, id, "SNACK", "1");
        delete("/api/v1/foods/" + id, token).andExpect(status().isNoContent());
        get("/api/v1/diary", token).andExpect(jsonPath("$.entries", hasSize(1)))
                .andExpect(jsonPath("$.entries[0].foodName").value("Gran's cake"))
                .andExpect(jsonPath("$.totals.kcal").value(300.0));
        get("/api/v1/diary/recent-foods", token).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void waterIsLoggedPerDay() throws Exception {
        String token = signUp("drinker");
        String id = JsonPath.read(body(post("/api/v1/water", token, "{\"ml\":250}").andExpect(status().isCreated())), "$.id");
        post("/api/v1/water", token, "{\"ml\":500}").andExpect(status().isCreated());
        get("/api/v1/water", token).andExpect(jsonPath("$.totalMl").value(750)).andExpect(jsonPath("$.entries", hasSize(2)));
        post("/api/v1/water", token, "{\"ml\":5}").andExpect(status().isBadRequest());
        post("/api/v1/water", token, "{\"ml\":9000}").andExpect(status().isBadRequest());
        post("/api/v1/water", token, "{\"ml\":2000}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFIRMATION_REQUIRED"));
        post("/api/v1/water", token, "{\"ml\":2000,\"confirmUnusual\":true}").andExpect(status().isCreated());
        delete("/api/v1/water/" + id, token).andExpect(status().isNoContent());
        get("/api/v1/water", token).andExpect(jsonPath("$.totalMl").value(2500));
        String other = signUp("thirsty");
        delete("/api/v1/water/" + id, other).andExpect(status().isNotFound());
    }

    @Test
    void summaryWithoutProfileStillShowsWhatWasEaten() throws Exception {
        String token = signUp("newbie");
        log(token, foodId(token, "egg"), "BREAKFAST", "2");
        post("/api/v1/water", token, "{\"ml\":500}").andExpect(status().isCreated());
        get("/api/v1/diary/summary", token).andExpect(status().isOk())
                .andExpect(jsonPath("$.targetStatus").value("INCOMPLETE"))
                .andExpect(jsonPath("$.consumed.kcal").value(156.0))
                .andExpect(jsonPath("$.entryCount").value(1))
                .andExpect(jsonPath("$.water.consumedMl").value(500))
                .andExpect(jsonPath("$.water.targetIsDefault").value(true))
                .andExpect(jsonPath("$.targets").doesNotExist());
    }

    @Test
    void summaryComparesTheDayWithTheTargets() throws Exception {
        String token = signUp("tracker");
        put("/api/v1/profile", token, FULL_PROFILE).andExpect(status().isOk());
        double target = num(body(get("/api/v1/targets", token)), "$.targets.kcal");
        double waterTarget = num(body(get("/api/v1/targets", token)), "$.targets.waterMl");
        log(token, foodId(token, "nshima"), "LUNCH", "1");   // 280 kcal
        post("/api/v1/water", token, "{\"ml\":500}").andExpect(status().isCreated());

        String s = body(get("/api/v1/diary/summary", token).andExpect(status().isOk())
                .andExpect(jsonPath("$.targetStatus").value("READY")));
        assertEquals(280.0, num(s, "$.consumed.kcal"), 0.01);
        assertEquals(target - 280.0, num(s, "$.remaining.kcal"), 0.01);
        assertEquals(Math.round(280.0 * 100 / target), num(s, "$.kcalPercent"), 0.01);
        assertEquals(waterTarget, num(s, "$.water.targetMl"), 0.01);
        assertEquals(false, JsonPath.read(s, "$.water.targetIsDefault"));
        assertEquals(Math.round(500.0 * 100 / waterTarget), num(s, "$.water.percent"), 0.01);
    }
}