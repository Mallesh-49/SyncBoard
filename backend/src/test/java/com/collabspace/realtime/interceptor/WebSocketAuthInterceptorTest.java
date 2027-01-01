package com.collabspace.realtime.interceptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.collabspace.auth.security.CustomUserDetailsService;
import com.collabspace.auth.security.JwtTokenProvider;
import com.collabspace.auth.security.UserPrincipal;
import com.collabspace.board.model.Board;
import com.collabspace.board.model.BoardMember;
import com.collabspace.board.model.BoardRole;
import com.collabspace.board.security.BoardPermissionService;
import com.collabspace.common.exception.ForbiddenException;
import com.collabspace.user.model.User;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.socket.WebSocketHandler;

@ExtendWith(MockitoExtension.class)
class WebSocketAuthInterceptorTest {

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private CustomUserDetailsService userDetailsService;

    @Mock
    private BoardPermissionService boardPermissionService;

    @InjectMocks
    private WebSocketAuthInterceptor interceptor;

    @Test
    void rejectsMissingOrInvalidTokenWith401() {
        ServerHttpRequest request = mock(ServerHttpRequest.class);
        ServerHttpResponse response = mock(ServerHttpResponse.class);
        when(request.getURI()).thenReturn(URI.create("ws://localhost:8080/ws/boards/" + UUID.randomUUID()));

        boolean allowed = interceptor.beforeHandshake(request, response, mock(WebSocketHandler.class), new HashMap<>());

        assertThat(allowed).isFalse();
        verify(response).setStatusCode(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void rejectsNonBoardMemberWith403() {
        UUID boardId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        User user = new User("ada@collabspace.dev", "hash", "Ada");
        ReflectionTestUtils.setField(user, "id", userId);

        ServerHttpRequest request = mock(ServerHttpRequest.class);
        ServerHttpResponse response = mock(ServerHttpResponse.class);
        when(request.getURI()).thenReturn(URI.create("ws://localhost:8080/ws/boards/" + boardId + "?token=valid-jwt"));
        when(jwtTokenProvider.validateToken("valid-jwt")).thenReturn(true);
        when(jwtTokenProvider.extractUserId("valid-jwt")).thenReturn(userId);
        when(userDetailsService.loadUserById(userId)).thenReturn(new UserPrincipal(user));
        when(boardPermissionService.requireMember(boardId, userId)).thenThrow(new ForbiddenException("No access"));

        boolean allowed = interceptor.beforeHandshake(request, response, mock(WebSocketHandler.class), new HashMap<>());

        assertThat(allowed).isFalse();
        verify(response).setStatusCode(HttpStatus.FORBIDDEN);
    }

    @Test
    void populatesSessionAttributesForAuthorizedMember() {
        UUID boardId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        User user = new User("ada@collabspace.dev", "hash", "Ada");
        ReflectionTestUtils.setField(user, "id", userId);
        BoardMember member = new BoardMember(mock(Board.class), user, BoardRole.EDITOR);

        ServerHttpRequest request = mock(ServerHttpRequest.class);
        ServerHttpResponse response = mock(ServerHttpResponse.class);
        when(request.getURI()).thenReturn(URI.create("ws://localhost:8080/ws/boards/" + boardId + "?token=valid-jwt"));
        when(jwtTokenProvider.validateToken("valid-jwt")).thenReturn(true);
        when(jwtTokenProvider.extractUserId("valid-jwt")).thenReturn(userId);
        when(userDetailsService.loadUserById(userId)).thenReturn(new UserPrincipal(user));
        when(boardPermissionService.requireMember(boardId, userId)).thenReturn(member);

        Map<String, Object> attrs = new HashMap<>();
        boolean allowed = interceptor.beforeHandshake(request, response, mock(WebSocketHandler.class), attrs);

        assertThat(allowed).isTrue();
        assertThat(attrs.get(WebSocketAuthInterceptor.ATTR_BOARD_ID)).isEqualTo(boardId);
        assertThat(attrs.get(WebSocketAuthInterceptor.ATTR_USER_ID)).isEqualTo(userId);
        assertThat(attrs.get(WebSocketAuthInterceptor.ATTR_DISPLAY_NAME)).isEqualTo("Ada");
        assertThat(attrs.get(WebSocketAuthInterceptor.ATTR_BOARD_ROLE)).isEqualTo(BoardRole.EDITOR);
    }
}
