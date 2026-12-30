package com.collabspace.board.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.collabspace.board.model.Board;
import com.collabspace.board.model.BoardMember;
import com.collabspace.board.model.BoardRole;
import com.collabspace.board.repository.BoardMemberRepository;
import com.collabspace.board.repository.BoardRepository;
import com.collabspace.common.exception.ForbiddenException;
import com.collabspace.common.exception.ResourceNotFoundException;
import com.collabspace.user.model.User;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BoardPermissionServiceTest {

    @Mock
    private BoardRepository boardRepository;

    @Mock
    private BoardMemberRepository boardMemberRepository;

    @InjectMocks
    private BoardPermissionService permissionService;

    @Test
    void throwsNotFoundWhenBoardDoesNotExist() {
        UUID boardId = UUID.randomUUID();
        when(boardRepository.existsById(boardId)).thenReturn(false);

        assertThatThrownBy(() -> permissionService.requireMember(boardId, UUID.randomUUID()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void throwsForbiddenWhenUserIsNotBoardMember() {
        UUID boardId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(boardRepository.existsById(boardId)).thenReturn(true);
        when(boardMemberRepository.findByBoardIdAndUserId(boardId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> permissionService.requireMember(boardId, userId))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void viewerCannotEditBoard() {
        UUID boardId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        BoardMember viewer = new BoardMember(mock(Board.class), mock(User.class), BoardRole.VIEWER);

        when(boardRepository.existsById(boardId)).thenReturn(true);
        when(boardMemberRepository.findByBoardIdAndUserId(boardId, userId)).thenReturn(Optional.of(viewer));

        assertThat(permissionService.requireMember(boardId, userId)).isEqualTo(viewer);
        assertThatThrownBy(() -> permissionService.requireEditor(boardId, userId))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void editorCanEditButNotOwnBoard() {
        UUID boardId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        BoardMember editor = new BoardMember(mock(Board.class), mock(User.class), BoardRole.EDITOR);

        when(boardRepository.existsById(boardId)).thenReturn(true);
        when(boardMemberRepository.findByBoardIdAndUserId(boardId, userId)).thenReturn(Optional.of(editor));

        assertThat(permissionService.requireEditor(boardId, userId)).isEqualTo(editor);
        assertThatThrownBy(() -> permissionService.requireOwner(boardId, userId))
                .isInstanceOf(ForbiddenException.class);
    }
}
