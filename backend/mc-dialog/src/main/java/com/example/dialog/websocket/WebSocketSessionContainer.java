package com.example.dialog.websocket;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class WebSocketSessionContainer {

    private final Map<UUID, Set<WebSocketSession>> sessions =
            new ConcurrentHashMap<>();

    public void addSession(UUID userId, WebSocketSession session) {
        sessions.compute(userId, (id, userSessions) -> {
            if (userSessions == null) {
                userSessions = ConcurrentHashMap.newKeySet();
            }

            userSessions.add(session);
            return userSessions;
        });
    }

    public void removeSession(UUID userId, WebSocketSession session) {
        sessions.computeIfPresent(userId, (id, userSessions) -> {
            userSessions.remove(session);
            return userSessions.isEmpty() ? null : userSessions;
        });
    }

    public Optional<WebSocketSession> getSession(UUID userId) {
        return getSessions(userId).stream()
                .filter(WebSocketSession::isOpen)
                .findFirst();
    }

    public Set<WebSocketSession> getSessions(UUID userId) {
        Set<WebSocketSession> userSessions = sessions.get(userId);

        return userSessions == null
                ? Set.of()
                : Set.copyOf(userSessions);
    }
}
