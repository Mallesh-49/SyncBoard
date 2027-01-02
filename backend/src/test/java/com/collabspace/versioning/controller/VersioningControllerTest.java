package com.collabspace.versioning.controller;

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
import com.collabspace.canvas.dto.CanvasElementDto;
import com.collabspace.canvas.model.ElementType;
import com.collabspace.common.config.SecurityConfig;
import com.collabspace.common.exception.GlobalExceptionHandler;
import com.collabspace.user.model.User;
import com.collabspace.versioning.dto.SnapshotSummaryResponse;
import com.collabspace.versioning.service.VersioningService;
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

@WebMvcTest(VersioningController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class, JwtAuthenticationFilter.class, JwtTokenProvider.class})
@TestPropertySource(properties = {
        "app.cors.allowed-origins=http://localhost:5173",
        "app.jwt.secret=test-secret-key-for-unit-and-integration-tests-32-chars",
        "app.jwt.expiration-ms=3600000"
})
class VersioningControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private VersioningService versioningService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void snapshotsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/boards/{boardId}/snapshots", UUID.randomUUID()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createsAndRestoresSnapshotForAuthenticatedUser() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID boardId = UUID.randomUUID();
        UUID snapshotId = UUID.randomUUID();

        User mockUser = new User("ada@collabspace.dev", "hash", "Ada");
        ReflectionTestUtils.setField(mockUser, "id", userId);
        UserPrincipal principal = new UserPrincipal(mockUser);

        SnapshotSummaryResponse summary = new SnapshotSummaryResponse(
                snapshotId, boardId, 2L, "Milestone 1", 3, "Ada", Instant.now()
        );
        CanvasElementDto restored = new CanvasElementDto(
                UUID.randomUUID(), boardId, ElementType.RECTANGLE, 10, 20, 100, 80, 0, 1,
                Map.of(), Map.of(), 1L, Instant.now()
        );

        when(versioningService.createSnapshot(eq(boardId), any(), eq(userId))).thenReturn(summary);
        when(versioningService.restoreSnapshot(boardId, snapshotId, userId)).thenReturn(List.of(restored));

        mockMvc.perform(post("/api/v1/boards/{boardId}/snapshots", boardId)
                        .with(user(principal))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"label": "Milestone 1"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.label").value("Milestone 1"))
                .andExpect(jsonPath("$.version").value(2));

        mockMvc.perform(post("/api/v1/boards/{boardId}/snapshots/{snapshotId}/restore", boardId, snapshotId)
                        .with(user(principal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("RECTANGLE"));
    }
}
