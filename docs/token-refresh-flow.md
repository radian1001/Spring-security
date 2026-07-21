# Token Refresh Flow

How access/refresh tokens are issued and renewed in this app, as currently implemented.

## 1. Login issues both tokens

`AuthController.login()` -> `SignUpService.login()`:

1. `AuthenticationManager.authenticate()` checks username/password against the DB (via the configured `UserDetailsService` + `PasswordEncoder`).
2. On success, `authentication.getPrincipal()` gives back the `UserEntity`.
3. `JwtService` mints **two** JWTs from that entity:
   - `generateAccessToken()` — subject = user id, claims `email` + `roles`, expires in 10 minutes.
   - `generateRefreshToken()` — same claims, **also expires in 10 minutes** (see Gotchas).
4. Both tokens come back in `LoginResponseDto { id, accessToken, refreshToken }`.
5. The controller puts `accessToken` into an HttpOnly cookie named `accessToken` and returns the DTO (with both tokens) as the JSON body too.

Note: **no cookie is ever set for the refresh token.** The client only gets it in the JSON response body. If the frontend doesn't store it somewhere itself, it's lost after login.

## 2. Using the access token

Every request after login carries the access token as `Authorization: Bearer <token>` header (not the cookie — `JwtAuthFilter` only reads the header, never the cookie).

`JwtAuthFilter.doFilterInternal()`:
1. No `Bearer` header -> just pass through, unauthenticated.
2. Header present -> `JwtService.getUserIdFromToken()` verifies the signature and pulls the subject (user id) out of the claims.
3. If no `Authentication` already set in `SecurityContextHolder`, load the user by id and set a `UsernamePasswordAuthenticationToken` as the current principal for the rest of the request.

No try/catch here — an expired or tampered token makes `parseSignedClaims()` throw, which is unhandled and turns into a 500 instead of a clean 401.

## 3. Refreshing the access token

`AuthController.refreshToken()` -> `SignUpService.refreshToken()`:

1. Reads the request cookies, finds the one named **`accessToken`** (yes — `accessToken`, not `refreshToken`), pulls its value.
2. If missing, throws `AuthenticationServiceException` ("Access token not found in cookies").
3. Passes that token string to `SignUpService.refreshToken(String refreshToken)`:
   - `jwtService.getUserIdFromToken()` decodes/verifies it, gets the user id.
   - Loads the `UserEntity` via `userService.findById()`.
   - Mints a **new** access token for that user.
   - Returns a `LoginResponseDto` with the new access token and the **same token string it was given back as `refreshToken`** (nothing new is generated here).
4. Controller returns this DTO as JSON. It does **not** set a new cookie, so the browser's `accessToken` cookie is now stale/out of sync with the token the client just received in the body.

## Gotchas / things that don't match a "real" refresh-token flow

- **There's no real separation between access and refresh tokens.** Both are signed the same way, with the same claims, same 10-minute expiry, from the same `secretKey()`. The refresh endpoint actually reads the cookie named `accessToken` and treats its value as if it were a refresh token — it works only because the two token types are structurally identical, not because there's an actual refresh-token concept enforced anywhere.
- **Refresh token expiry is 10 minutes**, same as the access token (`JwtService.java:43`). A real refresh token should outlive the access token (hours/days) — otherwise there's no benefit over just re-logging in.
- **No server-side refresh-token store.** Nothing is persisted in the DB to track issued refresh tokens, so there's no way to revoke one (logout, compromised token, etc.) short of waiting for expiry.
- **No rotation.** `refreshToken()` returns the exact same refresh token it was handed instead of issuing a new one — a leaked refresh token stays valid until it naturally expires.
- **New access token isn't re-cookied.** `/auth/refresh` returns the new token only in the JSON body; the `accessToken` cookie set at login is never updated, so cookie-based callers keep using the old (soon-to-expire) token.
- **`JWT_KEY` is a hardcoded string in `JwtService.java`** — fine for local dev, must move to config/secret store before this goes anywhere real.
- **Unhandled JWT exceptions** in both the filter and `getUserIdFromToken()` mean expired/invalid tokens surface as 500s, not 401s.

## Suggested fix direction (not yet implemented)

- Give access and refresh tokens distinct claims/expiry (e.g. access = 10–15 min, refresh = 7–30 days).
- Persist issued refresh tokens (id/hash + user id + expiry) so they can be revoked.
- On `/auth/refresh`: validate against the store, rotate (issue + persist a new refresh token, invalidate the old one), and set fresh cookies for both tokens.
- Read the refresh token from a cookie actually named `refreshToken`, and have login set that cookie too.
- Wrap JWT parsing in try/catch, map `ExpiredJwtException` / `JwtException` to 401.
