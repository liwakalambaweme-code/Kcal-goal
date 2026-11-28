# Slice 1: Register and verify email

Status: code written, tests written. Tests not yet run (see "Running the tests").

## Endpoints (all JSON, base path `/api/v1/auth`)

| Method and path | Purpose | Success |
|---|---|---|
| `POST /register` | Create an account (unverified) and email a 6-digit code | `201` `{userId, email, codeExpiresAt}` |
| `POST /verify-email` | Submit the code | `200` `{verified:true}` |
| `POST /resend-verification` | Ask for a new code | `202` `{message}` (same answer whether or not the email exists) |

### Register request
```json
{"username":"mbaweme","email":"me@example.com","password":"Passw0rdOK",
 "passwordConfirm":"Passw0rdOK","termsAccepted":true}
```

### Error shape (every error)
```json
{"status":409,"code":"USERNAME_TAKEN","message":"This username is already taken",
 "fieldErrors":[{"field":"username","message":"This username is already taken"}]}
```
Fields present only when relevant: `fieldErrors` (red outline + message under the field),
`retryAfterSeconds` (429 only, also sent as the `Retry-After` header), `attemptsRemaining` (wrong code).

| code | status | meaning |
|---|---|---|
| VALIDATION_FAILED | 400 | one or more fields invalid (see `fieldErrors`) |
| USERNAME_UNAVAILABLE | 400 | blocked or reserved username (neutral message, never says which word) |
| USERNAME_TAKEN | 409 | username used (compared ignoring case) |
| EMAIL_TAKEN | 409 | a verified account already uses this email |
| INVALID_CODE | 400 | wrong code; `attemptsRemaining` says how many tries are left |
| CODE_NOT_ACTIVE | 400 | no usable code (nullified after 5 wrong tries, replaced, used, or unknown email) |
| CODE_EXPIRED | 400 | older than 10 minutes |
| RESEND_COOLDOWN | 429 | asked again too soon; see `retryAfterSeconds` |
| RESEND_LIMIT | 429 | more than 5 codes in the last hour |
| CONFLICT | 409 | two people grabbed the same name at the same instant |
| MALFORMED_REQUEST / INTERNAL_ERROR | 400 / 500 | unreadable body / our bug |

## Rules implemented
- Username: 3 to 30 characters, any characters except `@`, spaces and control characters; unique ignoring case.
- Blocked usernames: whole-word match after lowercasing and undoing look-alikes (`adm1n` = `admin`). Words live in
  `blocked-usernames.txt` (reserved words only) plus an optional private file set by `kcalgoal.blocked-usernames-file`.
- Email: syntax check, stored lowercase, unique ignoring case, max 254. Unicode addresses not supported yet.
- Password: 8 to 64 characters, at least one letter and one digit, symbols allowed, must match the confirm field,
  at most 72 bytes (BCrypt limit). Stored only as a BCrypt hash.
- Terms: must be accepted; the server stamps the current version (`kcalgoal.terms.current-version`) and the time.
- Code: 6 digits from `SecureRandom`; stored only as HMAC-SHA256 (keyed with your secret, bound to the user id).
  Valid 10 minutes, nullified after 5 wrong tries, single use, only the newest code works.
- Resend: 60-second cooldown, at most 5 codes per hour.
- Registering again with an email whose earlier attempt was never verified replaces that attempt (new username/password)
  and sends a fresh code. A verified email always gets `EMAIL_TAKEN`.
- Verifying an already-verified account returns 200 (harmless repeat).
- Email sending is a development stub that prints the code in the console. Replace `LoggingEmailSender` with a real
  provider before launch.

## Configuration
In `application.properties` (committed): TTL, attempts, cooldown, hourly cap, terms version.
In `application-local.properties` (NOT committed), required or the app will not start:
```
kcalgoal.verification.hmac-secret=<32 or more random characters>
```
Keep this value stable: changing it makes all outstanding codes unverifiable (they expire in 10 minutes anyway).

## Deliberately deferred
- Login, sessions, lockouts (slice 2). Security starter is not added yet; the endpoints are open.
- Idempotency-Key header for double-tapped Register: the "replace the pending attempt" rule already covers it.
- Real email delivery; sending after the database commit (matters once a real provider is used).
- Cleanup job for unverified accounts that never finish.
- Rate limiting per IP address (the limits above are per account).
- Age/date-of-birth check, phone verification, Google/Apple sign-in.

## Running the tests
1. One-time: create the test database (names assume your `kcal_app` user):
   `CREATE DATABASE kcalgoal_test OWNER kcal_app;`
2. From the project folder: `.\mvnw.cmd test`
The tests wipe the `users` table of `kcalgoal_test` before each test. They never touch `kcalgoal`.