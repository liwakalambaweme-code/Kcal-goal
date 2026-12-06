# Kcal-goal API reference (v1)

Base path `/api/v1`. JSON in and out over HTTPS. Send `Authorization: Bearer <token>` (from login) wherever the table says **login**.

## Errors
Every error uses one shape:

```json
{"status":400,"code":"VALIDATION_FAILED","message":"Some details need fixing.","fieldErrors":[{"field":"password","message":"..."}],"retryAfterSeconds":null,"attemptsRemaining":null}
```

Empty fields are left out. Common codes:

| Status | code | Meaning |
|---|---|---|
| 400 | VALIDATION_FAILED / MALFORMED_REQUEST / INVALID_PARAMETER | Impossible or unreadable input; `fieldErrors` says which box |
| 401 | UNAUTHORIZED | No or expired/ended session: log in again |
| 403 | FORBIDDEN, ADMIN_DISABLED, ADMIN_KEY_INVALID, others | Not allowed |
| 404 | NOT_FOUND | Does not exist (or belongs to someone else) |
| 409 | CONFIRMATION_REQUIRED | Unusual value: show "are you sure?" and resend with `confirmUnusual:true` |
| 409 | PROFILE_INCOMPLETE, TERMS_REQUIRED, CONSENT_REQUIRED, others | A needed step comes first |
| 429 | TOO_MANY_REQUESTS and lockout codes | Wait `retryAfterSeconds` (also the `Retry-After` header) |
| 503 | SOCIAL_LOGIN_NOT_CONFIGURED | Feature not set up on the server |

## Rate limits
`/api/v1/auth/**`: 60 requests per minute per IP address by default (`kcalgoal.rate-limit.auth-per-minute`).

## Endpoints

| Method | Path | What | Access |
|---|---|---|---|
| POST | `/api/v1/account/deletion` | Close account (30-day grace) | login |
| GET | `/api/v1/achievements` | Achievements | login |
| POST | `/api/v1/auth/register` | Create account | public |
| POST | `/api/v1/auth/verify-email` | Verify email with code | public |
| POST | `/api/v1/auth/resend-verification` | Send a new verification code | public |
| POST | `/api/v1/auth/login` | Log in (username or email) | public |
| POST | `/api/v1/auth/social` | Google/Apple sign-in | public |
| GET | `/api/v1/auth/me` | Who am I | login |
| POST | `/api/v1/auth/logout` | End this session (always 204) | public |
| POST | `/api/v1/auth/logout-all` | End all sessions | login |
| POST | `/api/v1/auth/login-code/request` | Email a login code | public |
| POST | `/api/v1/auth/login-code/verify` | Log in with the code | public |
| POST | `/api/v1/auth/password-reset/request` | Email a reset code | public |
| POST | `/api/v1/auth/password-reset/confirm` | Set new password with code | public |
| POST | `/api/v1/auth/change-password` | Change password | login |
| GET | `/api/v1/coach/suggestion` | Workout suggestion per muscle group | login |
| GET | `/api/v1/coach/balance` | Muscle-group balance | login |
| POST | `/api/v1/devices` | Register device | login |
| GET | `/api/v1/devices` | List devices | login |
| PUT | `/api/v1/devices/{id}/primary` | Make device primary | login |
| DELETE | `/api/v1/devices/{id}` | Remove device | login |
| POST | `/api/v1/steps` | Report today's steps | login |
| GET | `/api/v1/steps` | Steps for a day | login |
| GET | `/api/v1/steps/history` | Steps history | login |
| GET | `/api/v1/diary` | Diary for a day | login |
| GET | `/api/v1/diary/summary` | Day totals vs targets | login |
| GET | `/api/v1/diary/recent-foods` | Recently eaten foods | login |
| POST | `/api/v1/diary/entries` | Log food | login |
| PUT | `/api/v1/diary/entries/{id}` | Change a diary entry | login |
| DELETE | `/api/v1/diary/entries/{id}` | Delete a diary entry | login |
| POST | `/api/v1/water` | Log water | login |
| GET | `/api/v1/water` | Water for a day | login |
| DELETE | `/api/v1/water/{id}` | Delete water entry | login |
| GET | `/api/v1/energy` | Burned vs eaten for a day | login |
| GET | `/api/v1/exercises` | Search exercises | login |
| GET | `/api/v1/exercises/groups` | Muscle groups | login |
| GET | `/api/v1/exercises/{id}` | One exercise | login |
| POST | `/api/v1/exercises` | Add custom exercise | login |
| DELETE | `/api/v1/exercises/{id}` | Delete custom exercise | login |
| GET | `/api/v1/foods` | Search foods | login |
| GET | `/api/v1/foods/mine` | My custom foods | login |
| GET | `/api/v1/foods/{id}` | One food | login |
| POST | `/api/v1/foods` | Add custom food | login |
| DELETE | `/api/v1/foods/{id}` | Delete custom food | login |
| GET | `/api/v1/goals/current` | Current goal | login |
| PUT | `/api/v1/goals/current` | Set goal | login |
| DELETE | `/api/v1/goals/current` | Clear goal | login |
| GET | `/api/v1/goals/history` | Goal history | login |
| GET | `/api/v1/notifications/preferences` | Reminder settings | login |
| PUT | `/api/v1/notifications/preferences` | Change reminder settings (needs consent) | login |
| GET | `/api/v1/profile` | Profile | login |
| PUT | `/api/v1/profile` | Update profile | login |
| GET | `/api/v1/recommendations/meals` | Meal suggestions | login |
| POST | `/api/v1/sleep` | Log sleep | login |
| POST | `/api/v1/sleep/wake` | Record wake-up | login |
| GET | `/api/v1/sleep` | Sleep summary | login |
| DELETE | `/api/v1/sleep/{id}` | Delete sleep entry | login |
| GET | `/api/v1/support` | Support contact info | public |
| PUT | `/api/v1/support` | Change support info | X-Admin-Key |
| GET | `/api/v1/targets` | Calorie/macro targets | login |
| PUT | `/api/v1/targets/calories` | Set calorie target | login |
| DELETE | `/api/v1/targets/calories` | Clear calorie target | login |
| POST | `/api/v1/weights` | Log weight | login |
| GET | `/api/v1/weights` | Weight history | login |
| GET | `/api/v1/weights/latest` | Latest weight | login |
| GET | `/api/v1/weights/progress` | Weight progress | login |
| DELETE | `/api/v1/weights/{id}` | Delete weigh-in | login |
| GET | `/api/v1/progress/exercises/{exerciseId}` | Progress on one exercise | login |
| POST | `/api/v1/workouts/manual` | Log a finished workout | login |
| POST | `/api/v1/workouts/live` | Start live workout | login |
| GET | `/api/v1/workouts/active` | Current live workout | login |
| GET | `/api/v1/workouts` | Workout history | login |
| GET | `/api/v1/workouts/stats` | Workout stats | login |
| GET | `/api/v1/workouts/{id}` | One workout | login |
| POST | `/api/v1/workouts/{id}/pause` | Pause | login |
| POST | `/api/v1/workouts/{id}/resume` | Resume | login |
| POST | `/api/v1/workouts/{id}/finish` | Finish | login |
| POST | `/api/v1/workouts/{id}/sets` | Add set | login |
| DELETE | `/api/v1/workouts/{id}/sets/{setId}` | Delete set | login |
| DELETE | `/api/v1/workouts/{id}` | Delete workout | login |

Dates are `YYYY-MM-DD` (query parameter `date`, default today in the user's time zone, Africa/Lusaka unless changed). Request and response field names are in each slice's document under `docs/`.
