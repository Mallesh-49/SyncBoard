package com.collabspace.canvas.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.collabspace.board.model.Board;
import com.collabspace.board.model.BoardMember;
import com.collabspace.board.model.BoardRole;
import com.collabspace.board.security.BoardPermissionService;
import com.collabspace.canvas.dto.CanvasElementDto;
import com.collabspace.canvas.dto.SaveCanvasElementRequest;
import com.collabspace.canvas.model.BoardCrdtState;
import com.collabspace.canvas.model.BoardElement;
import com.collabspace.canvas.model.ElementType;
import com.collabspace.canvas.repository.BoardCrdtStateRepository;
import com.collabspace.canvas.repository.BoardElementRepository;
import com.collabspace.common.exception.ForbiddenException;
import com.collabspace.common.exception.ResourceNotFoundException;
import com.collabspace.user.model.User;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class CanvasServiceTest {

    @Mock
    private BoardElementRepository elementRepository;

    @Mock
    private BoardCrdtStateRepository crdtStateRepository;

    @Mock
    private BoardPermissionService permissionService;

    @InjectMocks
    private CanvasService canvasService;

    @Test
    void createElementPersistsWhenUserIsEditor() {
        UUID boardId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID elementId = UUID.randomUUID();

        Board board = mock(Board.class);
        when(board.getId()).thenReturn(boardId);
        User user = mock(User.class);
        BoardMember editor = new BoardMember(board, user, BoardRole.EDITOR);

        when(permissionService.requireEditor(boardId, userId)).thenReturn(editor);
        when(elementRepository.save(any(BoardElement.class))).thenAnswer(inv -> inv.getArgument(0));

        SaveCanvasElementRequest request = new SaveCanvasElementRequest(
                elementId, ElementType.RECTANGLE, 10, 20, 120, 80, 0, 1,
                Map.of("fill", "#6366f1"), Map.of()
        );

        CanvasElementDto result = canvasService.createElement(boardId, request, userId);

        assertThat(result.id()).isEqualTo(elementId);
        assertThat(result.type()).isEqualTo(ElementType.RECTANGLE);
        assertThat(result.x()).isEqualTo(10);
        verify(elementRepository).save(any(BoardElement.class));
    }

    @Test
    void createElementRejectsViewer() {
        UUID boardId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(permissionService.requireEditor(boardId, userId))
                .thenThrow(new ForbiddenException("Editor or owner permission required"));

        SaveCanvasElementRequest request = new SaveCanvasElementRequest(
                null, ElementType.STICKY_NOTE, 0, 0, 150, 150, 0, 0, Map.of(), Map.of("text", "Hi")
        );

        assertThatThrownBy(() -> canvasService.createElement(boardId, request, userId))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void updateElementIncrementsVersion() {
        UUID boardId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID elementId = UUID.randomUUID();

        Board board = mock(Board.class);
        when(board.getId()).thenReturn(boardId);
        BoardMember editor = new BoardMember(board, mock(User.class), BoardRole.EDITOR);
        BoardElement existing = new BoardElement(elementId, board, ElementType.STICKY_NOTE);
        ReflectionTestUtils.setField(existing, "version", 1L);

        when(permissionService.requireEditor(boardId, userId)).thenReturn(editor);
        when(elementRepository.findByIdAndBoardId(elementId, boardId)).thenReturn(Optional.of(existing));
        when(elementRepository.save(any(BoardElement.class))).thenAnswer(inv -> inv.getArgument(0));

        SaveCanvasElementRequest request = new SaveCanvasElementRequest(
                elementId, ElementType.STICKY_NOTE, 50, 60, 180, 180, 0, 2,
                Map.of("fill", "#fef08a"), Map.of("text", "Updated")
        );

        CanvasElementDto updated = canvasService.updateElement(boardId, elementId, request, userId);

        assertThat(updated.version()).isEqualTo(2L);
        assertThat(updated.x()).isEqualTo(50);
    }

    @Test
    void deleteMissingElementThrowsNotFound() {
        UUID boardId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID elementId = UUID.randomUUID();

        when(permissionService.requireEditor(boardId, userId))
                .thenReturn(new BoardMember(mock(Board.class), mock(User.class), BoardRole.OWNER));
        when(elementRepository.findByIdAndBoardId(elementId, boardId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> canvasService.deleteElement(boardId, elementId, userId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void saveAndLoadCrdtState() {
        UUID boardId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        byte[] payload = new byte[]{1, 2, 3, 4};

        Board board = mock(Board.class);
        BoardMember editor = new BoardMember(board, mock(User.class), BoardRole.EDITOR);
        when(permissionService.requireEditor(boardId, userId)).thenReturn(editor);
        when(permissionService.requireMember(boardId, userId)).thenReturn(editor);
        when(crdtStateRepository.findById(boardId))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(new BoardCrdtState(board, payload, editor.getUser())));

        canvasService.saveCrdtState(boardId, payload, userId);
        verify(crdtStateRepository).save(any(BoardCrdtState.class));

        assertThat(canvasService.getCrdtState(boardId, userId)).contains(payload);
    }
}
