package com.collabspace.board.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.collabspace.auth.security.CustomUserDetailsService;
import com.collabspace.auth.security.JwtAuthenticationFilter;
import com.collabspace.auth.security.JwtTokenProvider;
import com.collabspace.auth.security.UserPrincipal;
import com.collabspace.board.dto.BoardResponse;
import com.collabspace.board.model.BoardRole;
import com.collabspace.board.service.BoardService;
import com.collabspace.common.config.SecurityConfig;
import com.collabspace.common.exception.GlobalExceptionHandler;
import com.collabspace.user.model.User;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(BoardController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class, JwtAuthenticationFilter.class, JwtTokenProvider.class})
@TestPropertySource(properties = {
        "app.cors.allowed-origins=http://localhost:5173",
        "app.jwt.secret=test-secret-key-for-unit-and-integration-tests-32-chars",
        "app.jwt.expiration-ms=3600000"
})
class BoardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BoardService boardService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void createBoardRequiresAuthentication() throws Exception {
        UUID workspaceId = UUID.randomUUID();
        mockMvc.perform(post("/api/v1/workspaces/{workspaceId}/boards", workspaceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Architecture Diagram"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createAndListBoardsForAuthenticatedUser() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        UUID boardId = UUID.randomUUID();

        User mockUser = new User("alice@example.com", "hash", "Alice");
        ReflectionTestUtils.setField(mockUser, "id", userId);
        UserPrincipal principal = new UserPrincipal(mockUser);

        BoardResponse response = new BoardResponse(
                boardId, workspaceId, "Architecture Diagram", "System design", false, 1L,
                BoardRole.OWNER, Instant.now(), Instant.now()
        );

        when(boardService.createBoard(eq(workspaceId), any(), eq(userId))).thenReturn(response);
        when(boardService.listWorkspaceBoards(workspaceId, userId)).thenReturn(List.of(response));

        mockMvc.perform(post("/api/v1/workspaces/{workspaceId}/boards", workspaceId)
                        .with(user(principal))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Architecture Diagram", "description": "System design"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Architecture Diagram"))
                .andExpect(jsonPath("$.role").value("OWNER"));

        mockMvc.perform(get("/api/v1/workspaces/{workspaceId}/boards", workspaceId)
                        .with(user(principal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(boardId.toString()));
    }
}
