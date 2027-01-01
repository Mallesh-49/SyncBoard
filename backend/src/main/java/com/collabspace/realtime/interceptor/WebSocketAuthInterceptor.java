package com.collabspace.realtime.interceptor;

import com.collabspace.auth.security.CustomUserDetailsService;
import com.collabspace.auth.security.JwtTokenProvider;
import com.collabspace.auth.security.UserPrincipal;
import com.collabspace.board.model.BoardMember;
import com.collabspace.board.security.BoardPermissionService;
import java.net.URI;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Authenticates WebSocket handshakes using a JWT query parameter and verifies board membership.
 */
@Component
public class WebSocketAuthInterceptor implements HandshakeInterceptor {

    public static final String ATTR_BOARD_ID = "boardId";
    public static final String ATTR_USER_ID = "userId";
    public static final String ATTR_DISPLAY_NAME = "displayName";
    public static final String ATTR_BOARD_ROLE = "boardRole";

    private final JwtTokenProvider jwtTokenProvider;
    private final CustomUserDetailsService userDetailsService;
    private final BoardPermissionService boardPermissionService;

    public WebSocketAuthInterceptor(
            JwtTokenProvider jwtTokenProvider,
            CustomUserDetailsService userDetailsService,
            BoardPermissionService boardPermissionService
    ) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.userDetailsService = userDetailsService;
        this.boardPermissionService = boardPermissionService;
    }

    @Override
    public boolean beforeHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Map<String, Object> attributes
    ) {
        URI uri = request.getURI();
        UUID boardId = extractBoardId(uri.getPath());
        String token = UriComponentsBuilder.fromUri(uri).build().getQueryParams().getFirst("token");

        if (boardId == null || token == null || !jwtTokenProvider.validateToken(token)) {
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }

        try {
            UUID userId = jwtTokenProvider.extractUserId(token);
            UserPrincipal principal = userDetailsService.loadUserById(userId);
            BoardMember member = boardPermissionService.requireMember(boardId, userId);

            attributes.put(ATTR_BOARD_ID, boardId);
            attributes.put(ATTR_USER_ID, principal.getId());
            attributes.put(ATTR_DISPLAY_NAME, principal.getDisplayName());
            attributes.put(ATTR_BOARD_ROLE, member.getRole());
            return true;
        } catch (Exception ex) {
            response.setStatusCode(HttpStatus.FORBIDDEN);
            return false;
        }
    }

    @Override
    public void afterHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Exception exception
    ) {
        // No-op
    }

    private UUID extractBoardId(String path) {
        if (path == null) {
            return null;
        }
        String prefix = "/ws/boards/";
        int idx = path.indexOf(prefix);
        if (idx < 0) {
            return null;
        }
        String rawId = path.substring(idx + prefix.length());
        int slashIdx = rawId.indexOf('/');
        if (slashIdx >= 0) {
            rawId = rawId.substring(0, slashIdx);
        }
        try {
            return UUID.fromString(rawId);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
