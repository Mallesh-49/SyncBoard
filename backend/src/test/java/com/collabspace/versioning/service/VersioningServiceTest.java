package com.collabspace.versioning.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.collabspace.board.model.Board;
import com.collabspace.board.model.BoardMember;
import com.collabspace.board.model.BoardRole;
import com.collabspace.board.repository.BoardRepository;
import com.collabspace.board.security.BoardPermissionService;
import com.collabspace.canvas.dto.CanvasElementDto;
import com.collabspace.canvas.model.BoardElement;
import com.collabspace.canvas.model.ElementType;
import com.collabspace.canvas.repository.BoardCrdtStateRepository;
import com.collabspace.canvas.repository.BoardElementRepository;
import com.collabspace.collaboration.model.ActivityLog;
import com.collabspace.collaboration.repository.ActivityLogRepository;
import com.collabspace.common.exception.ForbiddenException;
import com.collabspace.user.model.User;
import com.collabspace.versioning.dto.CreateSnapshotRequest;
import com.collabspace.versioning.dto.SnapshotSummaryResponse;
import com.collabspace.versioning.model.BoardSnapshot;
import com.collabspace.versioning.repository.BoardSnapshotRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class VersioningServiceTest {

    @Mock
    private BoardSnapshotRepository snapshotRepository;
    @Mock
    private BoardElementRepository elementRepository;
    @Mock
    private BoardCrdtStateRepository crdtStateRepository;
    @Mock
    private BoardRepository boardRepository;
    @Mock
    private ActivityLogRepository activityLogRepository;
    @Mock
    private BoardPermissionService permissionService;

    private VersioningService versioningService;

    @BeforeEach
    void setUp() {
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        versioningService = new VersioningService(
                snapshotRepository,
                elementRepository,
                crdtStateRepository,
                boardRepository,
                activityLogRepository,
                permissionService,
                mapper
        );
    }

    @Test
    void createSnapshotCapturesElementsAndIncrementsBoardVersion() {
        UUID boardId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        Board board = mock(Board.class);
        when(board.getId()).thenReturn(boardId);
        when(board.incrementVersion()).thenReturn(2L);

        User user = new User("ada@collabspace.dev", "hash", "Ada");
        ReflectionTestUtils.setField(user, "id", userId);
        BoardMember editor = new BoardMember(board, user, BoardRole.EDITOR);

        BoardElement el = new BoardElement(UUID.randomUUID(), board, ElementType.RECTANGLE);
        el.setX(10);
        el.setY(20);

        when(permissionService.requireEditor(boardId, userId)).thenReturn(editor);
        when(elementRepository.findAllByBoardIdOrderByZIndexAscCreatedAtAsc(boardId)).thenReturn(List.of(el));
        when(crdtStateRepository.findById(boardId)).thenReturn(Optional.empty());
        when(snapshotRepository.save(any(BoardSnapshot.class))).thenAnswer(inv -> {
            BoardSnapshot s = inv.getArgument(0);
            ReflectionTestUtils.setField(s, "id", UUID.randomUUID());
            return s;
        });

        SnapshotSummaryResponse summary = versioningService.createSnapshot(
                boardId, new CreateSnapshotRequest("Before refactor"), userId
        );

        assertThat(summary.version()).isEqualTo(2L);
        assertThat(summary.label()).isEqualTo("Before refactor");
        assertThat(summary.elementCount()).isEqualTo(1);
        verify(activityLogRepository).save(any(ActivityLog.class));
    }

    @Test
    void restoreSnapshotReplacesElements() {
        UUID boardId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID snapshotId = UUID.randomUUID();
        UUID elId = UUID.randomUUID();

        Board board = mock(Board.class);
        when(board.getId()).thenReturn(boardId);
        User user = new User("ada@collabspace.dev", "hash", "Ada");
        BoardMember editor = new BoardMember(board, user, BoardRole.OWNER);

        List<Map<String, Object>> serialized = List.of(Map.of(
                "id", elId.toString(),
                "type", "STICKY_NOTE",
                "x", 100.0,
                "y", 150.0,
                "width", 180.0,
                "height", 160.0,
                "rotation", 0.0,
                "zIndex", 1,
                "style", Map.of(),
                "data", Map.of("text", "Restored")
        ));

        BoardSnapshot snapshot = new BoardSnapshot(board, 2L, "v2", serialized, null, user);
        ReflectionTestUtils.setField(snapshot, "id", snapshotId);

        when(permissionService.requireEditor(boardId, userId)).thenReturn(editor);
        when(snapshotRepository.findByIdAndBoardId(snapshotId, boardId)).thenReturn(Optional.of(snapshot));
        when(elementRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        List<CanvasElementDto> restored = versioningService.restoreSnapshot(boardId, snapshotId, userId);

        assertThat(restored).hasSize(1);
        assertThat(restored.get(0).id()).isEqualTo(elId);
        verify(elementRepository).deleteAllByBoardId(boardId);
        verify(crdtStateRepository).deleteById(boardId);
        verify(activityLogRepository).save(any(ActivityLog.class));
    }

    @Test
    void viewerCannotCreateSnapshot() {
        UUID boardId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(permissionService.requireEditor(boardId, userId))
                .thenThrow(new ForbiddenException("Editor or owner permission required"));

        assertThatThrownBy(() -> versioningService.createSnapshot(boardId, new CreateSnapshotRequest("v1"), userId))
                .isInstanceOf(ForbiddenException.class);
    }
}
