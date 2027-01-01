package com.collabspace.realtime.session;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.collabspace.board.model.BoardRole;
import com.collabspace.realtime.dto.PresenceUser;
import com.collabspace.realtime.interceptor.WebSocketAuthInterceptor;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

class RoomSessionManagerTest {

    @Test
    void tracksPresenceAndBroadcastsExcludingSender() throws Exception {
        RoomSessionManager manager = new RoomSessionManager();
        UUID boardId = UUID.randomUUID();
        UUID user1 = UUID.randomUUID();
        UUID user2 = UUID.randomUUID();

        WebSocketSession s1 = mockSession("s1", user1, "Ada", BoardRole.OWNER);
        WebSocketSession s2 = mockSession("s2", user2, "Grace", BoardRole.EDITOR);

        manager.join(boardId, s1);
        manager.join(boardId, s2);

        List<PresenceUser> presence = manager.listPresence(boardId);
        assertThat(presence).hasSize(2);

        manager.broadcastExcept(boardId, "s1", "{\"type\":\"CURSOR_MOVE\"}");

        verify(s1, never()).sendMessage(any());
        verify(s2).sendMessage(new TextMessage("{\"type\":\"CURSOR_MOVE\"}"));

        byte[] yjsBytes = new byte[]{1, 2, 3, 4};
        manager.broadcastBinaryExcept(boardId, "s1", yjsBytes);
        verify(s2).sendMessage(new BinaryMessage(yjsBytes));

        manager.leave(boardId, s1);
        assertThat(manager.listPresence(boardId)).hasSize(1);
    }

    private WebSocketSession mockSession(String id, UUID userId, String name, BoardRole role) {
        WebSocketSession session = mock(WebSocketSession.class);
        when(session.getId()).thenReturn(id);
        when(session.isOpen()).thenReturn(true);
        when(session.getAttributes()).thenReturn(Map.of(
                WebSocketAuthInterceptor.ATTR_USER_ID, userId,
                WebSocketAuthInterceptor.ATTR_DISPLAY_NAME, name,
                WebSocketAuthInterceptor.ATTR_BOARD_ROLE, role
        ));
        return session;
    }
}
