package com.authzen.pdp.store;

import com.authzen.pdp.model.SessionState;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SessionStore {

    private final ConcurrentHashMap<String, SessionState> sessions = new ConcurrentHashMap<>();

    public void register(String sessionId, String userId) {
        SessionState state = new SessionState(sessionId, userId, false, null, 0, Instant.now().toEpochMilli());
        sessions.put(sessionId, state);
    }

    public Optional<SessionState> get(String sessionId) {
        return Optional.ofNullable(sessions.get(sessionId));
    }

    public void revoke(String sessionId, String reason) {
        SessionState s = sessions.get(sessionId);
        if (s != null) {
            s.setRevoked(true);
            s.setRevokedReason(reason);
            s.setRevokedAt(Instant.now().toEpochMilli());
        }
    }

    public List<SessionState> getByUserId(String userId) {
        List<SessionState> result = new ArrayList<>();
        for (SessionState s : sessions.values()) {
            if (userId.equals(s.getUserId())) result.add(s);
        }
        return result;
    }

    public List<SessionState> getAll() {
        return new ArrayList<>(sessions.values());
    }
}
