# Slice 2: Login, sessions, lockout

## Endpoints (base `/api/v1/auth`)
| Method and path | Purpose | Success |
|---|---|---|
| `POST /login` | `{identifier, password}` (identifier = username or email) | `200` `{token, userId, username, email, emailVerified}` |
| `GET /me` | Who owns this token | `200` `{userId, username, email, emailVerified}` |
| `POST /logout` | End this session | `204` (always, even for an unknown token) |
| `POST /logout-all` | End every session of this user | `204` |

Protected calls send the header `Authorization: Bearer <token>`.

## Errors
| code | status | meaning |
|---|---|---|
| VALIDATION_FAILED | 400 | blank identifier or password |
| INVALID_CREDENTIALS | 401 | wrong password OR no such account (identical on purpose): "Incorrect details" |
| ACCOUNT_LOCKED | 429 | too many wrong passwords; `retryAfterSeconds` says when to try again |
| UNAUTHORIZED | 401 | missing, unknown, logged-out, or idle-expired token |

## Rules
- Username or email, both case-insensitive. Usernames cannot contain `@`, so there is no ambiguity.
- Unverified users can log in; `emailVerified:false` tells the app to show its dismissible banner.
- 5 wrong passwords starts a lockout and sends one email notice. Lockout lengths double: 15 min, 30 min, 1 h, 2 h,
  4 h... capped at 24 h. A successful login resets everything. While locked, the password is not even checked.
- Tokens: 32 random bytes; only the SHA-256 hash is stored. A session dies after 30 days of inactivity (any use
  refreshes it), on logout, or on logout-all.
- Unknown accounts still cost one password check, so response time does not reveal which accounts exist.

## Configuration (`application.properties`)
`kcalgoal.login.max-failed-attempts`, `kcalgoal.login.lockout-base`, `kcalgoal.login.lockout-cap`,
`kcalgoal.session.inactivity-timeout`.

## Database
`V4__sessions_and_lockout.sql`: three lockout columns on `users` and the `sessions` table.

## Deliberately deferred
- Email-code login and forgot-password (next slice).
- Primary device for step counting (needs a `user_devices` table; comes with the health slice).
- Only `/me`, logout and logout-all check tokens so far. The rest of the API will use the same check later.
- Per-IP rate limiting; password change; account deletion; Google/Apple sign-in.