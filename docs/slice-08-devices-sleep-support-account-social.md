# Slice 8: devices, energy, sleep, notifications, support, account deletion, social sign-in

## Devices and steps (`/api/v1/devices`, `/api/v1/steps`)
- First registered device is primary (max 5). `PUT /devices/{id}/primary` switches. Removing the primary promotes another.
- `POST /steps {deviceId, steps, date?}` = the day's total so far (replaces the earlier report). Only the primary device's
  steps count (`counted:false` otherwise). 0-100000, over 60000 asks to confirm.
- `GET /steps?date`, `GET /steps/history?days=7`. Distance = steps x 0.415 x height; walking kcal = 0.5 x kg x km (net of resting).

## Energy (`GET /api/v1/energy?date`)
resting (BMR) + walking + workouts (4 extra METs x kg x hours) = burned; balance = eaten - burned. Walking and workouts are
counted above resting so nothing is counted twice.

## Sleep (`/api/v1/sleep`)
`POST` bedtime (+ optional wake), `POST /wake` (typed or inferred from first phone pickup), `GET ?days=7` summary, `DELETE /{id}`.

## Notification preferences (`/api/v1/notifications/preferences`)
GET/PUT. Nothing can be switched on until the person consents (409 `CONSENT_REQUIRED`); `consent:false` withdraws and turns all off.

## Support info (`/api/v1/support`)
`GET` is public. `PUT` needs header `X-Admin-Key` equal to property `kcalgoal.admin.api-key` (blank = disabled, 403 `ADMIN_DISABLED`).
Put the real key in your gitignored `application-local.properties`.

## Account deletion (`POST /api/v1/account/deletion {password}`)
Phase 1: account closed, all sessions ended. Logging in again within 30 days restores it. Phase 2: nightly job (03:30) erases the
account and everything it owns (including custom foods/exercises) after 30 days, and removes accounts never email-verified after 14 days
(`kcalgoal.housekeeping.unverified-days`). Under-age accounts are closed with a date 60 days back, so they are never restorable.

## Google / Apple sign-in (`POST /api/v1/auth/social {provider, idToken, termsAccepted?}`)
ID token (RS256 JWT) verified with the JDK: signature against the provider's public keys (JWKS, cached 1 hour), issuer, audience, expiry;
other algorithms (including `none`) are refused. Configure `kcalgoal.social.google-client-ids` (comma separated) and
`kcalgoal.social.apple-client-id` in application-local.properties. Known identity -> log in; same verified email as an existing account -> link;
otherwise create an account (needs `termsAccepted:true`, else 409 `TERMS_REQUIRED`).

Changed existing files: `food/Food.java` (recommendable), `auth/LoginService.java` (restore closed accounts), `workout/WorkoutRepository.java` (onDay).
