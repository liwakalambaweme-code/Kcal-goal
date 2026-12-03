package com.kcalgoal.workout;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.kcalgoal.testsupport.ApiTestBase;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WorkoutFlowTest extends ApiTestBase {

    private static LocalDate today() {
        return LocalDate.now(ZoneId.of("Africa/Lusaka"));
    }

    @BeforeEach
    void cleanCustomExercises() {
        jdbc.execute("DELETE FROM exercises WHERE owner_user_id IS NOT NULL");
    }

    /** First catalogue exercise matching the search text (results are sorted by name). */
    private String exercise(String token, String text) throws Exception {
        return JsonPath.read(body(get("/api/v1/exercises?q=" + text, token).andExpect(status().isOk())), "$[0].id");
    }

    private String manual(String token, String exerciseId, int sets, String kg, int reps, LocalDate date) throws Exception {
        String res = body(post("/api/v1/workouts/manual", token, """
                {"date":"%s","title":"Session","exercises":[{"exerciseId":"%s","weightKg":%s,"reps":%d,"sets":%d}]}"""
                .formatted(date, exerciseId, kg, reps, sets)).andExpect(status().isCreated()));
        return JsonPath.read(res, "$.id");
    }

    private String startLive(String token) throws Exception {
        return JsonPath.read(body(post("/api/v1/workouts/live", token, "{\"title\":\"Leg day\"}")
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("ACTIVE"))), "$.id");
    }

    private String addSet(String token, String workoutId, String exerciseId, String kg, int reps) throws Exception {
        return body(post("/api/v1/workouts/" + workoutId + "/sets", token, """
                {"exerciseId":"%s","weightKg":%s,"reps":%d}""".formatted(exerciseId, kg, reps))
                .andExpect(status().isCreated()));
    }

    @Test
    void workoutEndpointsNeedLogin() throws Exception {
        get("/api/v1/workouts", null).andExpect(status().isUnauthorized());
        post("/api/v1/workouts/live", "bad-token", null).andExpect(status().isUnauthorized());
        get("/api/v1/coach/balance", null).andExpect(status().isUnauthorized());
    }

    @Test
    void aManualWorkoutRecordsFiveSetsOfSquats() throws Exception {
        String token = signUp("manual1");
        String squat = exercise(token, "squat");
        String res = body(post("/api/v1/workouts/manual", token, """
                {"title":"Leg day","durationMinutes":30,"exercises":[{"exerciseId":"%s","weightKg":80,"reps":8,"sets":5}]}"""
                .formatted(squat)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.totalSets").value(5))
                .andExpect(jsonPath("$.exercises", hasSize(1)))
                .andExpect(jsonPath("$.exercises[0].sets").value(5))
                .andExpect(jsonPath("$.sets[4].setNumber").value(5))
                .andExpect(jsonPath("$.exercises[0].muscleGroup").value("QUADRICEPS")));
        // 5 sets x 8 reps x 80 kg
        assertEquals(3200.0, num(res, "$.totalVolumeKg"), 0.01);
        assertEquals(80.0, num(res, "$.exercises[0].topWeightKg"), 0.01);
        assertEquals(1800.0, num(res, "$.elapsedSeconds"), 0.01);

        get("/api/v1/workouts", token).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Leg day"))
                .andExpect(jsonPath("$[0].durationSeconds").value(1800))
                .andExpect(jsonPath("$[0].totalSets").value(5))
                .andExpect(jsonPath("$[0].muscleGroups[0]").value("QUADRICEPS"));
        String id = JsonPath.read(res, "$.id");
        get("/api/v1/workouts/" + id, token).andExpect(status().isOk()).andExpect(jsonPath("$.sets", hasSize(5)));
    }

    @Test
    void manualWorkoutsAreChecked() throws Exception {
        String token = signUp("manual2");
        String squat = exercise(token, "squat");
        String line = """
                {"exercises":[{"exerciseId":"%s","weightKg":%s,"reps":%s,"sets":%s}]%s}""";

        // impossible values are refused
        post("/api/v1/workouts/manual", token, line.formatted(squat, "600", "5", "3", "")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        post("/api/v1/workouts/manual", token, line.formatted(squat, "-5", "5", "3", "")).andExpect(status().isBadRequest());
        post("/api/v1/workouts/manual", token, line.formatted(squat, "80", "0", "3", "")).andExpect(status().isBadRequest());
        post("/api/v1/workouts/manual", token, line.formatted(squat, "80", "5", "21", "")).andExpect(status().isBadRequest());
        post("/api/v1/workouts/manual", token, "{\"exercises\":[]}").andExpect(status().isBadRequest());
        post("/api/v1/workouts/manual", token, line.formatted(squat, "80", "5", "3",
                ",\"date\":\"" + today().plusDays(1) + "\"")).andExpect(status().isBadRequest());
        post("/api/v1/workouts/manual", token, line.formatted(squat, "80", "5", "3", ",\"durationMinutes\":0"))
                .andExpect(status().isBadRequest());
        post("/api/v1/workouts/manual", token, line.formatted("00000000-0000-0000-0000-000000000000", "80", "5", "3", ""))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("EXERCISE_NOT_FOUND"));

        // unusual values ask first, then are accepted when confirmed
        post("/api/v1/workouts/manual", token, line.formatted(squat, "350", "5", "3", "")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFIRMATION_REQUIRED"));
        post("/api/v1/workouts/manual", token, line.formatted(squat, "350", "5", "3", ",\"confirmUnusual\":true"))
                .andExpect(status().isCreated());
        post("/api/v1/workouts/manual", token, line.formatted(squat, "20", "75", "3", "")).andExpect(status().isConflict());
        post("/api/v1/workouts/manual", token, line.formatted(squat, "80", "5", "3", ",\"durationMinutes\":400"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.fieldErrors[0].field").value("durationMinutes"));

        // only the one confirmed workout was saved; the refused ones left nothing behind
        get("/api/v1/workouts", token).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void aLiveWorkoutCanBePausedResumedAndFinished() throws Exception {
        String token = signUp("live1");
        String squat = exercise(token, "squat");
        String id = startLive(token);

        post("/api/v1/workouts/live", token, null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WORKOUT_ALREADY_ACTIVE"));
        get("/api/v1/workouts/active", token).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));

        // the first ever set of an exercise is not a "record": there is nothing to beat yet
        addSet(token, id, squat, "60", 10);
        String second = addSet(token, id, squat, "60", 10);
        assertEquals(2, num(second, "$.set.setNumber"), 0.001);

        post("/api/v1/workouts/" + id + "/pause", token, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAUSED"));
        post("/api/v1/workouts/" + id + "/pause", token, null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATE"));
        post("/api/v1/workouts/" + id + "/sets", token, """
                {"exerciseId":"%s","weightKg":60,"reps":10}""".formatted(squat)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WORKOUT_PAUSED"));
        post("/api/v1/workouts/" + id + "/resume", token, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
        post("/api/v1/workouts/" + id + "/resume", token, null).andExpect(status().isConflict());
        addSet(token, id, squat, "60", 8);

        String done = body(post("/api/v1/workouts/" + id + "/finish", token, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.totalSets").value(3)));
        assertTrue(num(done, "$.elapsedSeconds") >= 0);
        // 60 x 10 + 60 x 10 + 60 x 8
        assertEquals(1680.0, num(done, "$.totalVolumeKg"), 0.01);

        get("/api/v1/workouts/active", token).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NO_ACTIVE_WORKOUT"));
        post("/api/v1/workouts/" + id + "/finish", token, null).andExpect(status().isConflict());
        post("/api/v1/workouts/" + id + "/sets", token, """
                {"exerciseId":"%s","weightKg":60,"reps":10}""".formatted(squat)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WORKOUT_FINISHED"));
        get("/api/v1/workouts", token).andExpect(jsonPath("$", hasSize(1)));
        // a new one can start now
        startLive(token);
    }

    @Test
    void anEmptyWorkoutCannotBeFinishedButCanBeDiscarded() throws Exception {
        String token = signUp("live2");
        String id = startLive(token);
        post("/api/v1/workouts/" + id + "/finish", token, null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMPTY_WORKOUT"));
        delete("/api/v1/workouts/" + id, token).andExpect(status().isNoContent());
        get("/api/v1/workouts/active", token).andExpect(status().isNotFound());
    }

    @Test
    void heavierSetsAreFlaggedAsPersonalRecordsAndProgressIsTracked() throws Exception {
        String token = signUp("records1");
        String bench = exercise(token, "bench");
        manual(token, bench, 3, "60", 10, today().minusDays(7));

        String id = startLive(token);
        String same = addSet(token, id, bench, "60", 10);
        assertEquals(false, JsonPath.read(same, "$.newPersonalRecord"));
        String heavier = addSet(token, id, bench, "65", 8);
        assertEquals(true, JsonPath.read(heavier, "$.newPersonalRecord"));
        assertEquals(60.0, num(heavier, "$.previousBestKg"), 0.01);
        // 65 x 8 -> 65 * (1 + 8/30) = 82.3
        assertEquals(82.3, num(heavier, "$.set.estimatedOneRepMaxKg"), 0.01);
        post("/api/v1/workouts/" + id + "/finish", token, null).andExpect(status().isOk());

        String progress = body(get("/api/v1/progress/exercises/" + bench, token).andExpect(status().isOk())
                .andExpect(jsonPath("$.exerciseName").value("Barbell Bench Press"))
                .andExpect(jsonPath("$.sessions", hasSize(2))));
        assertEquals(65.0, num(progress, "$.bestWeightKg"), 0.01);
        assertEquals(82.3, num(progress, "$.bestEstimatedOneRepMaxKg"), 0.01);
        assertEquals(5.0, num(progress, "$.topWeightChangeKg"), 0.01);
        // oldest first: the manual session a week ago, then today's
        assertEquals(60.0, num(progress, "$.sessions[0].topWeightKg"), 0.01);
        assertEquals(65.0, num(progress, "$.sessions[1].topWeightKg"), 0.01);
        assertEquals(1800.0, num(progress, "$.sessions[0].volumeKg"), 0.01);
    }

    @Test
    void statsAddUpTheLastDays() throws Exception {
        String token = signUp("stats1");
        manual(token, exercise(token, "squat"), 3, "100", 5, today());
        manual(token, exercise(token, "bench"), 2, "50", 10, today().minusDays(2));

        String stats = body(get("/api/v1/workouts/stats", token).andExpect(status().isOk())
                .andExpect(jsonPath("$.days").value(30))
                .andExpect(jsonPath("$.workouts").value(2))
                .andExpect(jsonPath("$.sets").value(5))
                .andExpect(jsonPath("$.byMuscleGroup", hasSize(2))));
        // 3 x 5 x 100 + 2 x 10 x 50
        assertEquals(2500.0, num(stats, "$.volumeKg"), 0.01);
        // 2 workouts in 30 days = 0.5 a week (rounded to one decimal)
        assertEquals(0.5, num(stats, "$.workoutsPerWeek"), 0.01);
        get("/api/v1/workouts/stats?days=7", token).andExpect(jsonPath("$.workouts").value(2));
        get("/api/v1/workouts/stats?days=3", token).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void theCoachSuggestsSmallSteps() throws Exception {
        String token = signUp("coach1");
        String bench = exercise(token, "bench");
        String plank = exercise(token, "plank");

        get("/api/v1/coach/suggestion?exerciseId=" + plank, token).andExpect(status().isOk())
                .andExpect(jsonPath("$.suggestedWeightKg").isEmpty())
                .andExpect(jsonPath("$.message").value(containsString("No history")));

        // 12 reps on every set at 50 kg: time to add weight
        manual(token, bench, 3, "50", 12, today());
        String s = body(get("/api/v1/coach/suggestion?exerciseId=" + bench, token).andExpect(status().isOk())
                .andExpect(jsonPath("$.exerciseName").value("Barbell Bench Press")));
        assertEquals(50.0, num(s, "$.lastTopWeightKg"), 0.01);
        assertEquals(52.5, num(s, "$.suggestedWeightKg"), 0.01);
        assertEquals(8, num(s, "$.suggestedReps"), 0.001);
    }

    @Test
    void theCoachShowsWhichMuscleGroupsWereMissed() throws Exception {
        String token = signUp("coach2");
        get("/api/v1/coach/balance", token).andExpect(status().isOk())
                .andExpect(jsonPath("$.trained", hasSize(0)))
                .andExpect(jsonPath("$.notTrained", hasSize(9)))
                .andExpect(jsonPath("$.message").value(containsString("No workouts")));

        manual(token, exercise(token, "squat"), 3, "80", 8, today());
        get("/api/v1/coach/balance", token).andExpect(status().isOk())
                .andExpect(jsonPath("$.days").value(14))
                .andExpect(jsonPath("$.trained", hasSize(1)))
                .andExpect(jsonPath("$.trained[0].muscleGroup").value("QUADRICEPS"))
                .andExpect(jsonPath("$.notTrained", hasSize(8)));
        get("/api/v1/coach/balance?days=3", token).andExpect(status().isBadRequest());
    }

    @Test
    void workoutsArePrivateAndSetsCanBeRemoved() throws Exception {
        String a = signUp("privatea");
        String b = signUp("privateb");
        String squat = exercise(a, "squat");

        String live = startLive(a);
        String firstSet = addSet(a, live, squat, "70", 8);
        addSet(a, live, squat, "70", 8);
        String setId = JsonPath.read(firstSet, "$.set.id");

        get("/api/v1/workouts/" + live, b).andExpect(status().isNotFound());
        post("/api/v1/workouts/" + live + "/pause", b, null).andExpect(status().isNotFound());
        post("/api/v1/workouts/" + live + "/sets", b, """
                {"exerciseId":"%s","weightKg":70,"reps":8}""".formatted(squat)).andExpect(status().isNotFound());
        delete("/api/v1/workouts/" + live + "/sets/" + setId, b).andExpect(status().isNotFound());
        delete("/api/v1/workouts/" + live, b).andExpect(status().isNotFound());
        get("/api/v1/workouts", b).andExpect(jsonPath("$", hasSize(0)));
        get("/api/v1/workouts/active", b).andExpect(status().isNotFound());

        // another person cannot use my custom exercise either
        String custom = JsonPath.read(body(post("/api/v1/exercises", a,
                "{\"name\":\"Sandbag carry\",\"muscleGroup\":\"BACK\"}").andExpect(status().isCreated())), "$.id");
        post("/api/v1/workouts/manual", b, """
                {"exercises":[{"exerciseId":"%s","weightKg":20,"reps":10}]}""".formatted(custom))
                .andExpect(status().isNotFound());

        delete("/api/v1/workouts/" + live + "/sets/" + setId, a).andExpect(status().isNoContent());
        get("/api/v1/workouts/" + live, a).andExpect(jsonPath("$.totalSets").value(1));
        delete("/api/v1/workouts/" + live + "/sets/" + setId, a).andExpect(status().isNotFound());
    }
}
