package com.employeemanagerment.demo.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.sql.ConnectionBuilder;
import java.time.Instant;

// Represents one active login session (one device/browser) for a user.
// We persist refresh tokens server-side instead of trusting the JWT alone so that:
//   1. A refresh token can be revoked (delete the row) before it naturally expires -
//      e.g. logout, "log out other devices", or a suspected leaked token.
//   2. We can cap how many sessions a single user is allowed to hold at once
//      (see SessionService.SESSION_LIMIT) - without a DB record, there's no way
//      to know how many refresh tokens are "live" for a user.
//   3. We can tell genuinely idle/stale sessions apart from active ones via lastUsedAt.
// A stateless JWT alone can't support any of this - anyone holding the token stays
// valid until expiry, with no way to check it against a revocation list or a limit.
@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SessionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // The actual refresh token string issued to the client for this session.
    // Looked up on every /auth/refresh call (SessionRepo.findByRefreshToken) to
    // confirm the token is still recognized server-side, not just cryptographically valid.
    private String refreshToken;

    // Set on creation, then bumped every time this session is used to refresh
    // an access token (see SessionService.validateSession). Used to pick the
    // least-recently-used session to evict once a user hits SESSION_LIMIT.
    @CreationTimestamp
    private Instant lastUsedAt;

    // One user can have several sessions at once (e.g. logged in on phone + laptop),
    // so this is ManyToOne rather than a single session-per-user relationship.
    @ManyToOne
    private UserEntity user;


}
