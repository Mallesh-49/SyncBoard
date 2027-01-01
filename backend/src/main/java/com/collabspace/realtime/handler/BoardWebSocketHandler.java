package com.collabspace.realtime.handler;

import com.collabspace.board.model.BoardRole;
import com.collabspace.realtime.dto.PresenceUser;
import com.collabspace.realtime.dto.WsMessage;
import com.collabspace.realtime.dto.WsMessageType;
import com.collabspace.realtime.interceptor.WebSocketAuthInterceptor;
import com.collabspace.realtime.session.RoomSessionManager;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.AbstractWebSocketHandler;

/**
 * Handles JSON application events (presence, cursors) and binary Yjs CRDT updates.
 */
@Component
public class BoardWebSocketHandler extends AbstractWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(BoardWebSocketHandler.class);

    private final RoomSessionManager roomManager;
    private final ObjectMapper objectMapper;

    public BoardWebSocketHandler(RoomSessionManager roomManager, ObjectMapper objectMapper) {
        this.roomManager = roomManager;
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        UUID boardId = (UUID) session.getAttributes().get(WebSocketAuthInterceptor.ATTR_BOARD_ID);
        UUID userId = (UUID) session.getAttributes().get(WebSocketAuthInterceptor.ATTR_USER_ID);
        String displayName = (String) session.getAttributes().get(WebSocketAuthInterceptor.ATTR_DISPLAY_NAME);
        BoardRole role = (BoardRole) session.getAttributes().get(WebSocketAuthInterceptor.ATTR_BOARD_ROLE);

        roomManager.join(boardId, session);

        List<PresenceUser> users = roomManager.listPresence(boardId);
        WsMessage presenceState = new WsMessage(
                WsMessageType.PRESENCE_STATE,
                userId,
                displayName,
                objectMapper.valueToTree(Map.of("users", users))
        );
        roomManager.sendToSession(session, objectMapper.writeValueAsString(presenceState));

        WsMessage joined = new WsMessage(
                WsMessageType.USER_JOINED,
                userId,
                displayName,
                objectMapper.valueToTree(new PresenceUser(userId, displayName, role != null ? role.name() : "VIEWER"))
        );
        roomManager.broadcastExcept(boardId, session.getId(), objectMapper.writeValueAsString(joined));
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        UUID boardId = (UUID) session.getAttributes().get(WebSocketAuthInterceptor.ATTR_BOARD_ID);
        UUID userId = (UUID) session.getAttributes().get(WebSocketAuthInterceptor.ATTR_USER_ID);
        String displayName = (String) session.getAttributes().get(WebSocketAuthInterceptor.ATTR_DISPLAY_NAME);
        BoardRole role = (BoardRole) session.getAttributes().get(WebSocketAuthInterceptor.ATTR_BOARD_ROLE);

        WsMessage incoming;
        try {
            incoming = objectMapper.readValue(message.getPayload(), WsMessage.class);
        } catch (Exception ex) {
            sendError(session, "Invalid WebSocket message format");
            return;
        }

        if (incoming.type() == null) {
            sendError(session, "Message type is required");
            return;
        }

        if (isMutation(incoming.type()) && (role == null || !role.canEdit())) {
            sendError(session, "Editor or owner permission required for board mutations");
            return;
        }

        WsMessage outgoing = new WsMessage(
                incoming.type(),
                userId,
                displayName,
                incoming.payload()
        );
        roomManager.broadcastExcept(boardId, session.getId(), objectMapper.writeValueAsString(outgoing));
    }

    @Override
    protected void handleBinaryMessage(WebSocketSession session, BinaryMessage message) {
        UUID boardId = (UUID) session.getAttributes().get(WebSocketAuthInterceptor.ATTR_BOARD_ID);
        BoardRole role = (BoardRole) session.getAttributes().get(WebSocketAuthInterceptor.ATTR_BOARD_ROLE);

        if (role == null || !role.canEdit()) {
            sendError(session, "Editor or owner permission required for CRDT updates");
            return;
        }

        ByteBuffer buffer = message.getPayload();
        byte[] bytes = new byte[buffer.remaining()];
        buffer.get(bytes);
        roomManager.broadcastBinaryExcept(boardId, session.getId(), bytes);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        UUID boardId = (UUID) session.getAttributes().get(WebSocketAuthInterceptor.ATTR_BOARD_ID);
        UUID userId = (UUID) session.getAttributes().get(WebSocketAuthInterceptor.ATTR_USER_ID);
        String displayName = (String) session.getAttributes().get(WebSocketAuthInterceptor.ATTR_DISPLAY_NAME);

        if (boardId == null) {
            return;
        }
        roomManager.leave(boardId, session);

        try {
            WsMessage left = new WsMessage(
                    WsMessageType.USER_LEFT,
                    userId,
                    displayName,
                    objectMapper.valueToTree(Map.of("userId", userId))
            );
            roomManager.broadcastExcept(boardId, session.getId(), objectMapper.writeValueAsString(left));
        } catch (Exception ex) {
            log.warn("Failed to broadcast USER_LEFT for user {}", userId, ex);
        }
    }

    private boolean isMutation(WsMessageType type) {
        return type == WsMessageType.ELEMENT_CREATE
                || type == WsMessageType.ELEMENT_UPDATE
                || type == WsMessageType.ELEMENT_DELETE;
    }

    private void sendError(WebSocketSession session, String errorMessage) {
        try {
            JsonNode payload = objectMapper.valueToTree(Map.of("message", errorMessage));
            WsMessage error = new WsMessage(WsMessageType.ERROR, null, "system", payload);
            roomManager.sendToSession(session, objectMapper.writeValueAsString(error));
        } catch (Exception ex) {
            log.warn("Failed to send error message to session {}", session.getId(), ex);
        }
    }
}
