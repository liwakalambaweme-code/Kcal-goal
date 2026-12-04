# Slice 7: meal recommendations

`GET /api/v1/recommendations/meals?meal=LUNCH&date=2026-12-03` (meal required; date optional)

How it works
1. Needs a finished profile (otherwise 409 `PROFILE_INCOMPLETE`).
2. Budget for the meal = daily kcal target x meal share (breakfast 25%, lunch 35%, dinner 30%, snack 10%), minus what is
   already logged for that meal, never more than what is left today. Under 100 kcal left -> empty list and a message.
3. Every food in the database gets a role from its own numbers: SIDE (70 kcal or less), PROTEIN (30%+ of energy from
   protein), FAT (50%+ from fat, snacks only), CARB (50%+ from carbs), otherwise MIXED. Nothing is hard-coded by name.
4. A plate = one PROTEIN food + one CARB food (+ a SIDE when the budget is 300 kcal or more). Servings are in halves.
5. The goal picks the winner inside each role: lose weight favours protein per calorie and fewer calories, gain weight
   favours energy-dense foods, maintain is balanced. Building muscle adds weight to protein.
6. Foods already eaten today go to the back of the list (variety). Each item comes with 2 swaps of the same role.
7. Foods marked `recommendable = false` (sugar, soft drink, cooking oil, chips) are never suggested.
8. Wording only describes nutrition ("high in protein for few calories"); it never claims a food builds a muscle.

Files: `recommend/` (MealPlanner is pure and unit tested), migration V9 adds `foods.recommendable`.
