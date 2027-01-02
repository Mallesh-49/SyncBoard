package com.collabspace.canvas.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.collabspace.auth.security.CustomUserDetailsService;
import com.collabspace.auth.security.JwtAuthenticationFilter;
import com.collabspace.auth.security.JwtTokenProvider;
import com.collabspace.auth.security.UserPrincipal;
import com.collabspace.canvas.dto.CanvasElementDto;
import com.collabspace.canvas.model.ElementType;
import com.collabspace.canvas.service.CanvasService;
import com.collabspace.common.config.SecurityConfig;
import com.collabspace.common.exception.GlobalExceptionHandler;
import com.collabspace.user.model.User;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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

@WebMvcTest(CanvasController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class, JwtAuthenticationFilter.class, JwtTokenProvider.class})
@TestPropertySource(properties = {
        "app.cors.allowed-origins=http://localhost:5173",
        "app.jwt.secret=test-secret-key-for-unit-and-integration-tests-32-chars",
        "app.jwt.expiration-ms=3600000"
})
class CanvasControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CanvasService canvasService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void listElementsRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/boards/{boardId}/elements", UUID.randomUUID()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createListAndDeleteElementsForAuthenticatedUser() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID boardId = UUID.randomUUID();
        UUID elementId = UUID.randomUUID();

        User mockUser = new User("ada@collabspace.dev", "hash", "Ada");
        ReflectionTestUtils.setField(mockUser, "id", userId);
        UserPrincipal principal = new UserPrincipal(mockUser);

        CanvasElementDto dto = new CanvasElementDto(
                elementId, boardId, ElementType.STICKY_NOTE, 100, 120, 180, 180, 0, 1,
                Map.of("fill", "#fef08a"), Map.of("text", "Sprint goal"), 1L, Instant.now()
        );

        when(canvasService.createElement(eq(boardId), any(), eq(userId))).thenReturn(dto);
        when(canvasService.listElements(boardId, userId)).thenReturn(List.of(dto));

        mockMvc.perform(post("/api/v1/boards/{boardId}/elements", boardId)
                        .with(user(principal))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "id": "%s",
                                  "type": "STICKY_NOTE",
                                  "x": 100,
                                  "y": 120,
                                  "width": 180,
                                  "height": 180,
                                  "rotation": 0,
                                  "zIndex": 1,
                                  "style": {"fill": "#fef08a"},
                                  "data": {"text": "Sprint goal"}
                                }
                                """.formatted(elementId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("STICKY_NOTE"))
                .andExpect(jsonPath("$.data.text").value("Sprint goal"));

        mockMvc.perform(get("/api/v1/boards/{boardId}/elements", boardId)
                        .with(user(principal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(elementId.toString()));

        mockMvc.perform(delete("/api/v1/boards/{boardId}/elements/{elementId}", boardId, elementId)
                        .with(user(principal)))
                .andExpect(status().isNoContent());

        verify(canvasService).deleteElement(boardId, elementId, userId);
    }

    @Test
    void crdtStateGetAndPutWorkForAuthenticatedUser() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID boardId = UUID.randomUUID();
        User mockUser = new User("ada@collabspace.dev", "hash", "Ada");
        ReflectionTestUtils.setField(mockUser, "id", userId);
        UserPrincipal principal = new UserPrincipal(mockUser);

        byte[] bytes = new byte[]{7, 8, 9};
        when(canvasService.getCrdtState(boardId, userId))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(bytes));

        mockMvc.perform(get("/api/v1/boards/{boardId}/crdt-state", boardId).with(user(principal)))
                .andExpect(status().isNoContent());

        mockMvc.perform(put("/api/v1/boards/{boardId}/crdt-state", boardId)
                        .with(user(principal))
                        .contentType(MediaType.APPLICATION_OCTET_STREAM)
                        .content(bytes))
                .andExpect(status().isNoContent());

        verify(canvasService).saveCrdtState(boardId, bytes, userId);

        mockMvc.perform(get("/api/v1/boards/{boardId}/crdt-state", boardId).with(user(principal)))
                .andExpect(status().isOk())
                .andExpect(content().bytes(bytes));
    }
}
