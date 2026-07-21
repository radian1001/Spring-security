# Session Management

Why there's a `SessionEntity`/`SessionRepo`/`SessionService` at all, on top of the JWT refresh token, and how the pieces fit together.

## The problem this solves

A JWT (access or refresh token) is self-contained and stateless by design — `JwtService` can verify a token's signature and expiry with no database lookup at all. That's normally the point of JWTs, but it creates two problems for a **refresh** token specifically, which is meant to live much longer than an access token:

1. **No revocation.** If a refresh token leaks, or a user logs out, or you just want to force a device off — there's no way to invalidate a JWT before its `exp` claim says so. It stays valid until it naturally expires.
2. **No concurrency limit.** Nothing stops a user (or an attacker with stolen credentials) from generating an unbounded number of valid refresh tokens/sessions.

`SessionEntity` is the server-side record that fixes both: every issued refresh token gets a matching DB row. Refreshing an access token now requires **both** a cryptographically valid JWT **and** a matching, non-deleted session row. Delete the row → the token stops working immediately, even though the JWT itself would still verify fine.

## The pieces

### `SessionEntity` (`entity/SessionEntity.java`)
One row = one active login (one device/browser) for one user.

| Field | Purpose |
|---|---|
| `id` | PK |
| `user` | `@ManyToOne` — one user can have several concurrent sessions (phone + laptop, etc.), so this isn't a 1:1 relationship |
| `refreshToken` | The actual refresh token string handed to the client. This is what gets looked up on every refresh request. |
| `lastUsedAt` | Set on creation, bumped every time the session is used to refresh an access token. Used to find the least-recently-used session when a user hits the session cap. |

### `SessionRepo` (`repo/SessionRepo.java`)
- `findByUser(user)` — list all of a user's live sessions, used for the cap/eviction check.
- `findByRefreshToken(token)` — the revocation check. Empty result = token isn't recognized anymore (logged out, evicted, or never existed), regardless of what the JWT itself says.

### `SessionService` (`service/SessionService.java`)
- `SESSION_LIMIT = 2` — a user can have at most 2 concurrent sessions. This is a deliberate design choice (e.g. "logged in on 2 devices max"), not a technical constraint.
- `generateNewSession(user, refreshToken)` — called right after a successful login. If the user is already at the limit, deletes their oldest session (by `lastUsedAt`) before inserting the new one, so old/forgotten sessions get pushed out automatically instead of accumulating forever.
- `validateSession(refreshToken)` — called on every `/auth/refresh`. Looks the token up by value; if no row is found, throws (session was revoked/evicted/never existed). If found, updates `lastUsedAt` so this session is treated as "freshest" for future eviction decisions.

## How it plugs into login/refresh (`SignUpService.java`)

```
login():
  1. authenticationManager.authenticate(...)   // verify username/password
  2. jwtService.generateAccessToken(user)      // short-lived JWT
  3. jwtService.generateRefreshToken(user)     // longer-lived JWT
  4. sessionService.generateNewSession(user, refreshToken)   // <-- persist it, evict oldest if over the cap
  5. return both tokens to the client

refreshToken(refreshToken):
  1. jwtService.getUserIdFromToken(refreshToken)   // verify signature + expiry, extract user id
  2. sessionService.validateSession(refreshToken)  // <-- must have a live session row, or this throws
  3. jwtService.generateAccessToken(user)          // mint a new access token
  4. return new access token (+ same refresh token)
```

Both checks matter: JWT verification alone proves the token *hasn't been tampered with and hasn't expired* — it says nothing about whether the token has been revoked. `SessionService` is what adds revocability on top.

## Known issues (as of this write-up)

- **No rotation**: `refreshToken()` returns the exact same refresh token string it was given instead of issuing (and persisting) a new one. A stolen-but-not-yet-detected refresh token stays usable for its entire lifetime.
- **No explicit logout/revoke endpoint yet** — the plumbing (`sessionRepo.delete(...)`) exists via eviction, but there's no controller action that lets a user deliberately end their own session early.
- **Session cap is a hardcoded constant** (`SESSION_LIMIT = 2`) rather than configurable per-environment or per-user-role.
