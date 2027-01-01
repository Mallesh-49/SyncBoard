package com.collabspace.realtime.handler;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.collabspace.board.model.BoardRole;
import com.collabspace.realtime.interceptor.WebSocketAuthInterceptor;
import com.collabspace.realtime.session.RoomSessionManager;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

class BoardWebSocketHandlerTest {

    private final RoomSessionManager roomManager = mock(RoomSessionManager.class);
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final BoardWebSocketHandler handler = new BoardWebSocketHandler(roomManager, objectMapper);

    @Test
    void viewerCannotBroadcastElementMutation() throws Exception {
        UUID boardId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        WebSocketSession session = mock(WebSocketSession.class);
        when(session.getId()).thenReturn("s1");
        when(session.getAttributes()).thenReturn(Map.of(
                WebSocketAuthInterceptor.ATTR_BOARD_ID, boardId,
                WebSocketAuthInterceptor.ATTR_USER_ID, userId,
                WebSocketAuthInterceptor.ATTR_DISPLAY_NAME, "Viewer",
                WebSocketAuthInterceptor.ATTR_BOARD_ROLE, BoardRole.VIEWER
        ));

        handler.handleTextMessage(session, new TextMessage("{\"type\":\"ELEMENT_CREATE\",\"payload\":{}}"));

        verify(roomManager, never()).broadcastExcept(eq(boardId), eq("s1"), contains("ELEMENT_CREATE"));
        verify(roomManager).sendToSession(eq(session), contains("ERROR"));
    }

    @Test
    void editorCanBroadcastElementUpdateAndCursorMove() throws Exception {
        UUID boardId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        WebSocketSession session = mock(WebSocketSession.class);
        when(session.getId()).thenReturn("s1");
        when(session.getAttributes()).thenReturn(Map.of(
                WebSocketAuthInterceptor.ATTR_BOARD_ID, boardId,
                WebSocketAuthInterceptor.ATTR_USER_ID, userId,
                WebSocketAuthInterceptor.ATTR_DISPLAY_NAME, "Ada",
                WebSocketAuthInterceptor.ATTR_BOARD_ROLE, BoardRole.EDITOR
        ));

        handler.handleTextMessage(session, new TextMessage("{\"type\":\"ELEMENT_UPDATE\",\"payload\":{\"id\":\"e1\"}}"));

        verify(roomManager).broadcastExcept(eq(boardId), eq("s1"), contains("ELEMENT_UPDATE"));
    }

    @Test
    void viewerCannotBroadcastBinaryYjsUpdate() {
        UUID boardId = UUID.randomUUID();
        WebSocketSession session = mock(WebSocketSession.class);
        when(session.getAttributes()).thenReturn(Map.of(
                WebSocketAuthInterceptor.ATTR_BOARD_ID, boardId,
                WebSocketAuthInterceptor.ATTR_BOARD_ROLE, BoardRole.VIEWER
        ));

        handler.handleBinaryMessage(session, new BinaryMessage(new byte[]{1, 2, 3}));

        verify(roomManager, never()).broadcastBinaryExcept(eq(boardId), any(), any());
        verify(roomManager).sendToSession(eq(session), contains("ERROR"));
    }

    @Test
    void editorCanBroadcastBinaryYjsUpdate() {
        UUID boardId = UUID.randomUUID();
        WebSocketSession session = mock(WebSocketSession.class);
        when(session.getId()).thenReturn("s1");
        when(session.getAttributes()).thenReturn(Map.of(
                WebSocketAuthInterceptor.ATTR_BOARD_ID, boardId,
                WebSocketAuthInterceptor.ATTR_BOARD_ROLE, BoardRole.EDITOR
        ));

        byte[] payload = new byte[]{10, 20, 30};
        handler.handleBinaryMessage(session, new BinaryMessage(payload));

        verify(roomManager).broadcastBinaryExcept(boardId, "s1", payload);
    }
}
