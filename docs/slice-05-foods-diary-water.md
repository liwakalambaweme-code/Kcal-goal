# Slice 5: foods, supplements, daily diary, water, daily summary

All endpoints need `Authorization: Bearer <token>`. Dates are `YYYY-MM-DD`; "today" is the day in the person's own
time zone (default Africa/Lusaka). Errors use the usual JSON shape.

## Endpoints
| Method and path | What it does |
|---|---|
| GET `/api/v1/foods?q=&kind=` | Search foods and supplements by name or brand (max 30). `kind` is `FOOD` or `SUPPLEMENT`. Results include the person's own foods. |
| GET `/api/v1/foods/{id}` | One food |
| GET `/api/v1/foods/mine` | The person's own custom foods |
| POST `/api/v1/foods` | Add a custom food or supplement (nutrition per serving, for example from a packet label) |
| DELETE `/api/v1/foods/{id}` | Delete one of your own foods (built-in foods: 403 `CATALOGUE_FOOD`). The diary keeps its old entries. |
| GET `/api/v1/diary?date=` | One day: entries, the four meals with totals, and the day total |
| POST `/api/v1/diary/entries` | Log a food: `{"foodId":"...","meal":"BREAKFAST","servings":1.5,"date":"2026-12-01"}` (`date` optional) |
| PUT `/api/v1/diary/entries/{id}` | Change `meal` and/or `servings` |
| DELETE `/api/v1/diary/entries/{id}` | Remove an entry |
| GET `/api/v1/diary/recent-foods` | Up to 15 foods logged most recently, for quick re-logging |
| GET `/api/v1/diary/summary?date=` | Home-screen numbers: eaten, targets, what is left, percent, water |
| POST `/api/v1/water` | `{"ml":250,"date":"..."}` (`date` optional) |
| GET `/api/v1/water?date=` | Water for a day: total and each drink |
| DELETE `/api/v1/water/{id}` | Remove a drink |

Meals are `BREAKFAST`, `LUNCH`, `DINNER`, `SNACK`. Supplements are logged exactly like foods
(`kind` only separates them in the app), so their calories and macros count in the day totals.

## Rules and "are you sure?"
- Servings: 0.1 to 100 (outside that: 400). More than 10 servings: 409 `CONFIRMATION_REQUIRED`; resend with `"confirmUnusual": true`.
- Dates cannot be in the future (400) or before 2020.
- Water: 10 to 3000 ml (outside that: 400). Over 1500 ml in one go asks for confirmation.
- Custom food: more than 5000 kcal, more than 500 g of one macro, or macros heavier than the serving weight are refused (400).
  Over 1500 kcal, or calories that disagree with the macros by more than 35% (and over 75 kcal), ask for confirmation.
- At most 500 custom foods per person (409 `CUSTOM_FOOD_LIMIT`).
- Each diary entry stores a copy of the food's name and nutrition per serving, so editing or deleting a custom
  food never changes past days. Entry totals are rounded to 1 decimal; day totals add the rounded entry totals.

## Summary
`targetStatus` is `READY` when the profile can produce targets, otherwise `INCOMPLETE` (and `targets`, `remaining`
and `kcalPercent` are null, with `missingForTargets` listing what to ask for). Water uses the personal water target
when ready, else a default of 2000 ml (`water.targetIsDefault: true`). `remaining` can go negative when the person
has eaten more than the target.

## Starter catalogue
Migration `V7__foods_diary_water.sql` adds about 40 everyday foods (nshima, kapenta, rape, beans, eggs, fruit, maheu ...)
and 6 generic supplements (whey, casein, mass gainer, creatine, BCAA, pre-workout). Values are typical figures per
serving and are estimates. A supplement's own label always wins, so people should add their exact product as a custom supplement.

## Files
New migration `V7__foods_diary_water.sql`. Packages `food` and `diary`. Nothing from earlier slices is replaced.
The `foods` table deliberately has no foreign key to `users`, so the test clean-up (`TRUNCATE users CASCADE`) cannot wipe the catalogue.

## Tests
`FoodRulesTest` (checks and rounding, no database) and `FoodDiaryFlowTest` (the whole flow). Run: `.\mvnw.cmd clean test`