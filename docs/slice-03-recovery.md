# Slice 3: Email-code login, forgot password, change password

## Endpoints (base `/api/v1/auth`)
| Method and path | Body | Success |
|---|---|---|
| `POST /login-code/request` | `{identifier}` (username or email) | `202` always, same text for every account |
| `POST /login-code/verify` | `{identifier, code}` | `200` same as `/login`: `{token, userId, username, email, emailVerified}` |
| `POST /password-reset/request` | `{email}` | `202` always |
| `POST /password-reset/confirm` | `{email, code, newPassword, newPasswordConfirm}` | `200` `{message}` |
| `POST /change-password` (Bearer) | `{currentPassword, newPassword, newPasswordConfirm}` | `200` `{message}` |

## Errors
Same JSON shape as before. New or reused codes: `INVALID_CODE` (with `attemptsRemaining`), `CODE_NOT_ACTIVE`,
`CODE_EXPIRED`, `WRONG_PASSWORD` (400, field `currentPassword`), `UNAUTHORIZED` (401), `VALIDATION_FAILED`.

## Rules
- Only accounts with a verified email can use emailed codes. Others get the same 202 and no email.
- Codes: 6 digits, 10 minutes, 5 wrong tries then dead, single use, only the newest works. Same settings as
  email verification (`kcalgoal.verification.*`). Stored only as keyed hashes. The purpose (LOGIN or PASSWORD_RESET)
  is part of the hash, so one kind of code can never be used for the other.
- Requests inside the 60-second cooldown or over 5 per hour quietly send nothing and still return 202
  (an error would reveal which accounts exist).
- Code login works while the password is locked out and clears that lockout.
- Password reset sets the new password, clears any lockout, ends ALL sessions, and emails a "password changed" notice.
  A typo in the confirmation field is checked first and does not use up a code attempt.
- Change password: needs the current password; keeps the session that made the request, ends all others, emails
  the notice. New password rules are the same as registration.

## Database
`V5__auth_codes.sql`: table `auth_codes` (purpose LOGIN or PASSWORD_RESET).

## Deliberately deferred
- Limiting wrong "current password" guesses on `/change-password` (needs the session to be stolen first).
- Real email delivery (the dev stub prints to the console).
- Per-IP rate limiting.