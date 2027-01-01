package com.collabspace.realtime.session;

import com.collabspace.board.model.BoardRole;
import com.collabspace.realtime.dto.PresenceUser;
import com.collabspace.realtime.interceptor.WebSocketAuthInterceptor;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

/**
 * In-memory room registry mapping board IDs to active WebSocket sessions.
 */
@Component
public class RoomSessionManager {

    private static final Logger log = LoggerFactory.getLogger(RoomSessionManager.class);

    private final Map<UUID, Set<WebSocketSession>> rooms = new ConcurrentHashMap<>();

    public void join(UUID boardId, WebSocketSession session) {
        rooms.computeIfAbsent(boardId, id -> ConcurrentHashMap.newKeySet()).add(session);
    }

    public void leave(UUID boardId, WebSocketSession session) {
        Set<WebSocketSession> sessions = rooms.get(boardId);
        if (sessions != null) {
            sessions.remove(session);
            if (sessions.isEmpty()) {
                rooms.remove(boardId);
            }
        }
    }

    public List<PresenceUser> listPresence(UUID boardId) {
        Set<WebSocketSession> sessions = rooms.getOrDefault(boardId, Set.of());
        Map<UUID, PresenceUser> uniqueUsers = new LinkedHashMap<>();

        for (WebSocketSession session : sessions) {
            if (!session.isOpen()) {
                continue;
            }
            UUID userId = (UUID) session.getAttributes().get(WebSocketAuthInterceptor.ATTR_USER_ID);
            String displayName = (String) session.getAttributes().get(WebSocketAuthInterceptor.ATTR_DISPLAY_NAME);
            BoardRole role = (BoardRole) session.getAttributes().get(WebSocketAuthInterceptor.ATTR_BOARD_ROLE);
            if (userId != null && !uniqueUsers.containsKey(userId)) {
                uniqueUsers.put(userId, new PresenceUser(userId, displayName, role != null ? role.name() : "VIEWER"));
            }
        }
        return new ArrayList<>(uniqueUsers.values());
    }

    public void broadcastExcept(UUID boardId, String excludedSessionId, String payload) {
        Set<WebSocketSession> sessions = rooms.getOrDefault(boardId, Set.of());
        TextMessage message = new TextMessage(payload);

        for (WebSocketSession session : sessions) {
            if (!session.isOpen() || session.getId().equals(excludedSessionId)) {
                continue;
            }
            sendSafe(session, message);
        }
    }

    public void sendToSession(WebSocketSession session, String payload) {
        if (session.isOpen()) {
            sendSafe(session, new TextMessage(payload));
        }
    }

    public void broadcastBinaryExcept(UUID boardId, String excludedSessionId, byte[] payload) {
        Set<WebSocketSession> sessions = rooms.getOrDefault(boardId, Set.of());
        BinaryMessage message = new BinaryMessage(payload);

        for (WebSocketSession session : sessions) {
            if (!session.isOpen() || session.getId().equals(excludedSessionId)) {
                continue;
            }
            sendBinarySafe(session, message);
        }
    }

    private void sendSafe(WebSocketSession session, TextMessage message) {
        try {
            synchronized (session) {
                session.sendMessage(message);
            }
        } catch (IOException ex) {
            log.warn("Failed to send WebSocket message to session {}", session.getId(), ex);
        }
    }

    private void sendBinarySafe(WebSocketSession session, BinaryMessage message) {
        try {
            synchronized (session) {
                session.sendMessage(message);
            }
        } catch (IOException ex) {
            log.warn("Failed to send binary WebSocket message to session {}", session.getId(), ex);
        }
    }
}
