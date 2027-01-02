package com.collabspace.collaboration.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.collabspace.auth.security.CustomUserDetailsService;
import com.collabspace.auth.security.JwtAuthenticationFilter;
import com.collabspace.auth.security.JwtTokenProvider;
import com.collabspace.auth.security.UserPrincipal;
import com.collabspace.collaboration.dto.CommentResponse;
import com.collabspace.collaboration.dto.NotificationResponse;
import com.collabspace.collaboration.service.CollaborationService;
import com.collabspace.common.config.SecurityConfig;
import com.collabspace.common.exception.GlobalExceptionHandler;
import com.collabspace.user.model.User;
import java.time.Instant;
import java.util.List;
import java.util.Map;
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

@WebMvcTest(CollaborationController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class, JwtAuthenticationFilter.class, JwtTokenProvider.class})
@TestPropertySource(properties = {
        "app.cors.allowed-origins=http://localhost:5173",
        "app.jwt.secret=test-secret-key-for-unit-and-integration-tests-32-chars",
        "app.jwt.expiration-ms=3600000"
})
class CollaborationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CollaborationService collaborationService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void commentsRequireAuth() throws Exception {
        mockMvc.perform(get("/api/v1/boards/{boardId}/comments", UUID.randomUUID()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createsCommentAndMarksNotificationRead() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID boardId = UUID.randomUUID();
        UUID commentId = UUID.randomUUID();
        UUID notifId = UUID.randomUUID();

        User mockUser = new User("ada@collabspace.dev", "hash", "Ada");
        ReflectionTestUtils.setField(mockUser, "id", userId);
        UserPrincipal principal = new UserPrincipal(mockUser);

        CommentResponse comment = new CommentResponse(
                commentId, boardId, null, null, userId, "Ada", "Looks great!", false, Map.of(), Instant.now()
        );
        when(collaborationService.createComment(eq(boardId), any(), eq(userId))).thenReturn(comment);
        when(collaborationService.listNotifications(userId)).thenReturn(List.of(
                new NotificationResponse(notifId, boardId, "MENTION", "Grace mentioned you", false, Instant.now())
        ));
        when(collaborationService.markNotificationRead(notifId, userId)).thenReturn(
                new NotificationResponse(notifId, boardId, "MENTION", "Grace mentioned you", true, Instant.now())
        );

        mockMvc.perform(post("/api/v1/boards/{boardId}/comments", boardId)
                        .with(user(principal))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content": "Looks great!"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.content").value("Looks great!"));

        mockMvc.perform(get("/api/v1/notifications").with(user(principal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].read").value(false));

        mockMvc.perform(patch("/api/v1/notifications/{id}/read", notifId).with(user(principal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.read").value(true));
    }
}
