package com.employeemanagerment.demo.repo;

import com.employeemanagerment.demo.entity.SessionEntity;
import com.employeemanagerment.demo.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SessionRepo extends JpaRepository<SessionEntity, Long> {

    // Pulls every session currently open for a user, so SessionService can
    // check it against SESSION_LIMIT and find the oldest one to evict.
    List<SessionEntity> findByUser(UserEntity user);

    // Looks a session up by the refresh token value itself - this is the
    // server-side check that makes a refresh token revocable. If the row has
    // been deleted (logout, eviction, admin revoke), this returns empty even
    // though the JWT itself would still parse/verify fine.
    Optional<SessionEntity> findByRefreshToken(String refreshToken);
}
