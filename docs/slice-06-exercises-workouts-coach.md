# Slice 6: exercises, workouts, progress and coach

All endpoints need `Authorization: Bearer <token>`. Errors use the usual shape (`code`, `message`, `fieldErrors`).

## Exercises `/api/v1/exercises`
- `GET ?muscleGroup=CHEST&q=squat` list/search (catalogue + your own). `GET /groups` counts per group (9 groups). `GET /{id}` with steps.
- `POST` create a custom exercise (private, max 100). `DELETE /{id}` own only; built-in -> 403 `CATALOGUE_EXERCISE`.
- 48 exercises are seeded in V8 across CHEST, BACK, SHOULDERS, ARMS (focus Biceps/Triceps), ABDOMINALS, QUADRICEPS, HAMSTRINGS, CALVES, GLUTES.

## Workouts `/api/v1/workouts`
- `POST /manual` `{date?, title?, durationMinutes?, exercises:[{exerciseId, weightKg, reps, sets?}]}` e.g. 5 sets of squats at 80 kg x 8 reps = `sets:5, weightKg:80, reps:8`. Saved as COMPLETED.
- Live: `POST /live` (timer starts, one open workout at a time -> 409 `WORKOUT_ALREADY_ACTIVE`), `GET /active` (404 `NO_ACTIVE_WORKOUT`), `POST /{id}/pause`, `/resume`, `/finish` (needs at least one set -> 409 `EMPTY_WORKOUT`), `POST /{id}/sets` (`newPersonalRecord` true when heavier than ever before; paused -> 409 `WORKOUT_PAUSED`), `DELETE /{id}/sets/{setId}`, `DELETE /{id}` discard.
- `GET` history (`?limit`), `GET /{id}`, `GET /stats?days=30` (7-365).
- Duration = start to end minus paused time. Volume = weight x reps. Estimated 1RM = Epley.
- Limits: 0-500 kg (over 300 asks "are you sure"), 1-100 reps (over 50 asks), 1-20 sets per line, 200 per workout.

## Progress `/api/v1/progress/exercises/{id}`
One point per training day (oldest first), best weight, best estimated 1RM, change in top weight.

## Coach `/api/v1/coach`
- `GET /suggestion?exerciseId=` 12+ reps on every top set -> add 2.5 kg and aim for 8; otherwise keep the weight and add one rep (max 12).
- `GET /balance?days=14` muscle groups trained and not trained. The coach never claims anything grows a specific muscle.

## Notes
- Tables: exercises (no FK to users), workouts, workout_sets (FK users CASCADE). Slice 8 must also delete custom exercises by owner_user_id.
- Tests live in `src/test/java`: WorkoutMathTest, CoachRulesTest (no database), ExerciseFlowTest, WorkoutFlowTest.
