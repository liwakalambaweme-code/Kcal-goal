# Slice 4: profile, goals, calorie targets, weight history, achievements

All endpoints need `Authorization: Bearer <token>` (from login). Errors use the usual JSON shape
(`status`, `code`, `message`, `fieldErrors`).

## Endpoints
| Method and path | What it does |
|---|---|
| GET `/api/v1/profile` | Profile, plus `missingForTargets` (what is still needed for personal targets) |
| PUT `/api/v1/profile` | Change any of: `dateOfBirth` or `age`, `sex`, `height`, `weight`, `activityLevel`, `trainingLevel`, `heightUnit`, `weightUnit`, `timeZone`, `onboardingStatus`. Send only what changes. |
| GET / PUT / DELETE `/api/v1/goals/current` | Read, set (replaces the old goal) or cancel the goal |
| GET `/api/v1/goals/history` | All goals, newest first |
| GET `/api/v1/targets` | Calories, protein, carbs, fat, water. `status` is `READY` or `INCOMPLETE` |
| PUT / DELETE `/api/v1/targets/calories` | Set or clear your own calorie target |
| POST `/api/v1/weights` | Record a weigh-in (one per day; saving again replaces it) |
| GET `/api/v1/weights?from=&to=` | History (default last 90 days) |
| GET `/api/v1/weights/latest`, `/progress` | Latest entry; change and goal progress |
| DELETE `/api/v1/weights/{id}` | Remove an entry |
| GET `/api/v1/achievements` | Weight milestones earned |

## Input formats
- Height: `{"value":180,"unit":"CM"}` (unit `CM`, `IN` or `FT`) or `{"feet":5,"inches":10}`.
- Weight: `{"value":150,"unit":"LB"}` (`KG` or `LB`). Stored in kg.
- Everything is stored in cm and kg; `heightUnit` and `weightUnit` only record how the person likes to see values.

## "Are you sure?" (unusual values)
Unusual but possible values (for example 210 kg at 5'10", 30 kg, 18 ft, or 6 kg lost overnight) get HTTP 409 with
`code: CONFIRMATION_REQUIRED` and the message to show. Send the same request again with `"confirmUnusual": true`
to save it anyway. Impossible values (height over 600 cm, weight over 700 kg, and so on) are rejected with 400.

## Age policy
- Under 13: the account is closed at once (sessions ended, marked for deletion). The reply is 403 `UNDER_MINIMUM_AGE`.
- 13 to 17: no weight-loss goal (403 `GOAL_NOT_AVAILABLE_FOR_AGE`), no calorie deficit, protein capped, manual calorie
  target at least 1600.
- 18 and over: standard rules.
- If only `age` is sent, a date of birth is estimated and flagged `dobIsEstimate`.

## Goal rules
- Weight objective is one of `LOSE_WEIGHT`, `GAIN_WEIGHT`, `MAINTAIN_WEIGHT` (optional), and `buildMuscle` can be combined with it.
  Choosing `muscleFocus` (chest, back, shoulders, arms, abdominals, quadriceps, hamstrings, calves, glutes) turns `buildMuscle` on.
- No weight loss when BMI is below 18.5 or when the target weight would give a BMI below 18.5. No weight gain at BMI 30 or more.
- A loss target must be below the current weight, a gain target above it.

## How targets are worked out
Resting energy by Mifflin-St Jeor, times an activity factor (1.2 to 1.9). Loss defaults to 0.5 kg per week
(at most 1% of body weight, 0.25 if BMI is under 22 or age is 65 or more), never below 1500 kcal (male),
1200 (female) or 1350 (other). Gain defaults to 0.25 kg per week. Protein is 1.2 to 2.0 g per kg depending on the goal,
fat about 25% of calories, carbs the rest. Water is about 35 ml per kg. These are estimates, not medical advice.

## Achievements
Awarded only from recorded weigh-ins (no entries, no awards). Milestones are 1, 2, 5, 10, 15, 20, 25 kg and so on,
measured from the goal's start weight, plus `GOAL_COMPLETED` when the target weight is reached (the goal then becomes `ACHIEVED`).
Each is awarded once per goal.

## Files added or changed
New migration `V6__profile_goals_weight.sql`. Replaced files: `ApiException.java`, `GlobalExceptionHandler.java`.
Controllers use `@CurrentUser SessionUser user` to get the logged-in user.

## Tests
`TargetCalculatorTest` (calculations, no database) and `ProfileGoalsWeightFlowTest` (the whole flow).
Run: `.\mvnw.cmd clean test`