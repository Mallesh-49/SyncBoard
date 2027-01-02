package com.collabspace.collaboration.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.collabspace.board.model.Board;
import com.collabspace.board.model.BoardMember;
import com.collabspace.board.model.BoardRole;
import com.collabspace.board.repository.BoardMemberRepository;
import com.collabspace.board.security.BoardPermissionService;
import com.collabspace.collaboration.dto.CommentResponse;
import com.collabspace.collaboration.dto.CreateCommentRequest;
import com.collabspace.collaboration.model.ActivityLog;
import com.collabspace.collaboration.model.Comment;
import com.collabspace.collaboration.model.CommentReaction;
import com.collabspace.collaboration.model.Notification;
import com.collabspace.collaboration.repository.ActivityLogRepository;
import com.collabspace.collaboration.repository.CommentReactionRepository;
import com.collabspace.collaboration.repository.CommentRepository;
import com.collabspace.collaboration.repository.NotificationRepository;
import com.collabspace.common.exception.ForbiddenException;
import com.collabspace.user.model.User;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class CollaborationServiceTest {

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private CommentReactionRepository reactionRepository;

    @Mock
    private ActivityLogRepository activityLogRepository;

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private BoardMemberRepository boardMemberRepository;

    @Mock
    private BoardPermissionService permissionService;

    @InjectMocks
    private CollaborationService collaborationService;

    @Test
    void createCommentLogsActivityAndNotifiesMentionedMember() {
        UUID boardId = UUID.randomUUID();
        UUID authorId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        UUID commentId = UUID.randomUUID();

        Board board = mock(Board.class);
        when(board.getId()).thenReturn(boardId);
        when(board.getTitle()).thenReturn("Design Board");

        User author = new User("ada@collabspace.dev", "hash", "Ada");
        ReflectionTestUtils.setField(author, "id", authorId);

        User grace = new User("grace@collabspace.dev", "hash", "Grace");
        ReflectionTestUtils.setField(grace, "id", targetId);

        BoardMember commenter = new BoardMember(board, author, BoardRole.COMMENTER);
        BoardMember graceMember = new BoardMember(board, grace, BoardRole.EDITOR);

        when(permissionService.requireCommenter(boardId, authorId)).thenReturn(commenter);
        when(commentRepository.save(any(Comment.class))).thenAnswer(inv -> {
            Comment c = inv.getArgument(0);
            ReflectionTestUtils.setField(c, "id", commentId);
            return c;
        });
        when(boardMemberRepository.findAllByBoardId(boardId)).thenReturn(List.of(commenter, graceMember));

        CommentResponse res = collaborationService.createComment(
                boardId,
                new CreateCommentRequest(null, null, "Hey @grace please review this"),
                authorId
        );

        assertThat(res.authorName()).isEqualTo("Ada");
        assertThat(res.content()).contains("@grace");
        verify(activityLogRepository).save(any(ActivityLog.class));
        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    void viewerCannotCreateComment() {
        UUID boardId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(permissionService.requireCommenter(boardId, userId))
                .thenThrow(new ForbiddenException("Commenter, editor, or owner permission required"));

        assertThatThrownBy(() -> collaborationService.createComment(
                boardId, new CreateCommentRequest(null, null, "Hello"), userId
        )).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void toggleReactionAddsAndRemovesReaction() {
        UUID boardId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID commentId = UUID.randomUUID();

        Board board = mock(Board.class);
        when(board.getId()).thenReturn(boardId);
        User user = new User("ada@collabspace.dev", "hash", "Ada");
        ReflectionTestUtils.setField(user, "id", userId);
        BoardMember member = new BoardMember(board, user, BoardRole.COMMENTER);

        Comment comment = new Comment(board, null, null, user, "Nice!");
        ReflectionTestUtils.setField(comment, "id", commentId);

        when(permissionService.requireCommenter(boardId, userId)).thenReturn(member);
        when(commentRepository.findByIdAndBoardId(commentId, boardId)).thenReturn(Optional.of(comment));
        when(reactionRepository.findByCommentIdAndUserIdAndEmoji(commentId, userId, "👍"))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(new CommentReaction(comment, user, "👍")));
        when(reactionRepository.findAllByCommentIdIn(List.of(commentId))).thenReturn(List.of());

        collaborationService.toggleReaction(boardId, commentId, "👍", userId);
        verify(reactionRepository).save(any(CommentReaction.class));

        collaborationService.toggleReaction(boardId, commentId, "👍", userId);
        verify(reactionRepository).delete(any(CommentReaction.class));
    }
}
