# Slice 9: Spring Security and rate limiting

## The front desk (package `com.kcalgoal.security`)
Every request walks through this line before it reaches a controller:

1. `RateLimitFilter`   - only for `/api/v1/auth/**`: more than N requests per minute from one IP -> 429.
2. `BearerTokenFilter` - reads `Authorization: Bearer ...`; if `SessionService.authenticate` accepts it, records the user in the SecurityContext. Never rejects.
3. Rules in `SecurityConfig` - public or "must be logged in".
4. Controller - `@CurrentUser` now reads the user the filter recorded (`CurrentUserArgumentResolver`).

## Rules
| Address | Who may call |
|---|---|
| `/api/v1/auth/register, verify-email, resend-verification, login, login-code/*, password-reset/*, social` | anyone |
| `/api/v1/auth/logout` | anyone (always 204, even for an unknown token) |
| `/api/v1/auth/me, logout-all, change-password` | logged in |
| `GET /api/v1/support` | anyone |
| `PUT /api/v1/support` | anyone at the front desk, but the controller demands the `X-Admin-Key` header |
| `/error` | anyone (needed so error pages are not themselves blocked) |
| everything else | logged in; otherwise 401 `UNAUTHORIZED` JSON |

New controllers are protected by default: forgetting a check can no longer leave a door open.

## Other decisions
- CSRF is off: the app sends a token in a header by hand; no cookie is attached automatically, so there is nothing to forge.
- Stateless: no server-side web session; the token is the only memory.
- `UserDetailsService` bean returns an empty manager so Spring does not invent a random-password user.
- 401 and 403 are written by `ApiAuthenticationEntryPoint` and `ApiAccessDeniedHandler` in the same JSON shape as `ApiError`.
- 403 `FORBIDDEN` is ready for admin roles later; nothing uses it yet.

## Rate limiting
- `FixedWindowLimiter`: per key (the caller IP), at most `kcalgoal.rate-limit.auth-per-minute` requests per 60-second window (default 60; 0 switches off).
- Over the limit: 429, `code: TOO_MANY_REQUESTS`, `retryAfterSeconds`, and a `Retry-After` header.
- In memory, per server instance. If you ever run several backend copies, move the counters to a shared store (for example Redis).
- IMPORTANT in production: behind a reverse proxy the "caller IP" is the proxy's address unless the server is told to trust forwarded headers
  (`server.forward-headers-strategy=native` or `framework`, only when the proxy is yours). Mobile carriers also put many users behind one IP, so keep the limit generous.
- This is on top of the per-account lockout in slice 2: the lockout guards one account, the rate limit guards one address.
- Tests use `src/test/resources/application-test.properties` (limit 100000). `RateLimitFlowTest` sets its own limit of 3.

## Known small edge
Two "start live workout" requests at the same instant can reach the unique index and return the generic conflict answer instead of the friendly one.
