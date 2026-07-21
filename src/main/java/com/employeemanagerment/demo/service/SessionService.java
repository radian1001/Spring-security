package com.employeemanagerment.demo.service;

import com.employeemanagerment.demo.entity.SessionEntity;
import com.employeemanagerment.demo.entity.UserEntity;
import com.employeemanagerment.demo.repo.SessionRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

// Owns the server-side half of the refresh-token story: JwtService only knows
// how to mint/verify token *signatures*, it has no idea which tokens are still
// "allowed". SessionService is what makes a refresh token revocable and caps
// how many concurrent logins (devices/browsers) one user can hold at a time.
@Service
@RequiredArgsConstructor
public class SessionService {
    // Max concurrent sessions per user. Once a user tries to log in past this,
    // we don't just keep piling up rows - we evict their oldest session so an
    // old/forgotten device's refresh token stops working. Keeps the session
    // table bounded and limits how many refresh tokens can be "live" per user.
    private final static int SESSION_LIMIT=2;

    private final SessionRepo sessionRepo;

    // Called from SignUpService.login() right after a successful authentication,
    // once we already have a freshly-minted refresh token to persist.
    public void generateNewSession(UserEntity user,String refreshToken) {
        List<SessionEntity> sessionList= sessionRepo.findByUser(user);
        if(sessionList.size()>=SESSION_LIMIT){
            // Over the limit: find the least-recently-used session and kick it out
            // before adding the new one, so the user never exceeds SESSION_LIMIT
            // concurrent sessions. Sorted ascending by lastUsedAt -> first element
            // is the stalest session.
            sessionList.sort(Comparator.comparing(SessionEntity::getLastUsedAt));
            SessionEntity oldestSession=sessionList.getFirst();
            sessionRepo.delete(oldestSession);
        }

        // Persist the new session row - this is what SessionRepo.findByRefreshToken
        // will later look up on every /auth/refresh call.
        SessionEntity sessionEntity= SessionEntity.builder()
                .user(user)
                .refreshToken(refreshToken)
                .build();
        sessionRepo.save(sessionEntity);
    }

    // Called from SignUpService.refreshToken() before a new access token is
    // issued. This is the actual revocation check: even if the refresh token's
    // JWT signature and expiry are still valid, if there's no matching session
    // row (deleted via logout or LRU eviction above), refreshing must fail.
    public void validateSession(String refreshToken) {
        SessionEntity validatedSession= sessionRepo.findByRefreshToken(refreshToken).orElseThrow(()-> new RuntimeException("Session not found"));
        // Bump lastUsedAt so this session counts as "freshest" the next time
        // generateNewSession has to pick an LRU session to evict.
        validatedSession.setLastUsedAt(Instant.now());
        sessionRepo.save(validatedSession);
    }


}
