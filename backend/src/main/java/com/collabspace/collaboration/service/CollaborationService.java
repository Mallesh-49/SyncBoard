package com.collabspace.collaboration.service;

import com.collabspace.board.model.Board;
import com.collabspace.board.model.BoardMember;
import com.collabspace.board.repository.BoardMemberRepository;
import com.collabspace.board.security.BoardPermissionService;
import com.collabspace.collaboration.dto.ActivityLogResponse;
import com.collabspace.collaboration.dto.CommentResponse;
import com.collabspace.collaboration.dto.CreateCommentRequest;
import com.collabspace.collaboration.dto.NotificationResponse;
import com.collabspace.collaboration.model.ActivityLog;
import com.collabspace.collaboration.model.Comment;
import com.collabspace.collaboration.model.CommentReaction;
import com.collabspace.collaboration.model.Notification;
import com.collabspace.collaboration.repository.ActivityLogRepository;
import com.collabspace.collaboration.repository.CommentReactionRepository;
import com.collabspace.collaboration.repository.CommentRepository;
import com.collabspace.collaboration.repository.NotificationRepository;
import com.collabspace.common.exception.ResourceNotFoundException;
import com.collabspace.user.model.User;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CollaborationService {

    private static final Pattern MENTION_PATTERN = Pattern.compile("@([A-Za-z0-9._-]+)");

    private final CommentRepository commentRepository;
    private final CommentReactionRepository reactionRepository;
    private final ActivityLogRepository activityLogRepository;
    private final NotificationRepository notificationRepository;
    private final BoardMemberRepository boardMemberRepository;
    private final BoardPermissionService permissionService;

    public CollaborationService(
            CommentRepository commentRepository,
            CommentReactionRepository reactionRepository,
            ActivityLogRepository activityLogRepository,
            NotificationRepository notificationRepository,
            BoardMemberRepository boardMemberRepository,
            BoardPermissionService permissionService
    ) {
        this.commentRepository = commentRepository;
        this.reactionRepository = reactionRepository;
        this.activityLogRepository = activityLogRepository;
        this.notificationRepository = notificationRepository;
        this.boardMemberRepository = boardMemberRepository;
        this.permissionService = permissionService;
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> listComments(UUID boardId, UUID userId) {
        permissionService.requireMember(boardId, userId);
        List<Comment> comments = commentRepository.findAllByBoardIdOrderByCreatedAtAsc(boardId);
        if (comments.isEmpty()) {
            return List.of();
        }

        List<UUID> ids = comments.stream().map(Comment::getId).toList();
        Map<UUID, Map<String, Long>> reactionCountsByComment = reactionRepository.findAllByCommentIdIn(ids).stream()
                .collect(Collectors.groupingBy(
                        r -> r.getComment().getId(),
                        Collectors.groupingBy(CommentReaction::getEmoji, LinkedHashMap::new, Collectors.counting())
                ));

        return comments.stream()
                .map(c -> toResponse(c, reactionCountsByComment.getOrDefault(c.getId(), Map.of())))
                .toList();
    }

    @Transactional
    public CommentResponse createComment(UUID boardId, CreateCommentRequest request, UUID userId) {
        BoardMember commenter = permissionService.requireCommenter(boardId, userId);
        Board board = commenter.getBoard();
        User author = commenter.getUser();

        Comment saved = commentRepository.save(new Comment(
                board,
                request.elementId(),
                request.parentId(),
                author,
                request.content().trim()
        ));

        activityLogRepository.save(new ActivityLog(
                board,
                author,
                "COMMENT_ADDED",
                author.getDisplayName() + " commented: " + truncate(saved.getContent(), 80),
                Map.of("commentId", saved.getId().toString())
        ));

        notifyMentions(board, author, saved.getContent());

        return toResponse(saved, Map.of());
    }

    @Transactional
    public CommentResponse toggleResolve(UUID boardId, UUID commentId, boolean resolved, UUID userId) {
        BoardMember commenter = permissionService.requireCommenter(boardId, userId);
        Comment comment = commentRepository.findByIdAndBoardId(commentId, boardId)
                .orElseThrow(() -> new ResourceNotFoundException("Comment not found"));

        comment.setResolved(resolved);
        Comment saved = commentRepository.save(comment);

        activityLogRepository.save(new ActivityLog(
                commenter.getBoard(),
                commenter.getUser(),
                resolved ? "COMMENT_RESOLVED" : "COMMENT_REOPENED",
                commenter.getUser().getDisplayName() + (resolved ? " resolved a comment" : " reopened a comment"),
                Map.of("commentId", saved.getId().toString())
        ));

        return toResponse(saved, getReactionCounts(saved.getId()));
    }

    @Transactional
    public CommentResponse toggleReaction(UUID boardId, UUID commentId, String emoji, UUID userId) {
        BoardMember commenter = permissionService.requireCommenter(boardId, userId);
        Comment comment = commentRepository.findByIdAndBoardId(commentId, boardId)
                .orElseThrow(() -> new ResourceNotFoundException("Comment not found"));

        String normalizedEmoji = emoji.trim();
        Optional<CommentReaction> existing = reactionRepository.findByCommentIdAndUserIdAndEmoji(
                commentId, userId, normalizedEmoji
        );

        if (existing.isPresent()) {
            reactionRepository.delete(existing.get());
        } else {
            reactionRepository.save(new CommentReaction(comment, commenter.getUser(), normalizedEmoji));
        }

        return toResponse(comment, getReactionCounts(commentId));
    }

    @Transactional(readOnly = true)
    public List<ActivityLogResponse> listActivity(UUID boardId, UUID userId) {
        permissionService.requireMember(boardId, userId);
        return activityLogRepository.findTop50ByBoardIdOrderByCreatedAtDesc(boardId).stream()
                .map(ActivityLogResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> listNotifications(UUID userId) {
        return notificationRepository.findTop30ByRecipientIdOrderByCreatedAtDesc(userId).stream()
                .map(NotificationResponse::from)
                .toList();
    }

    @Transactional
    public NotificationResponse markNotificationRead(UUID notificationId, UUID userId) {
        Notification notification = notificationRepository.findByIdAndRecipientId(notificationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        notification.setRead(true);
        return NotificationResponse.from(notificationRepository.save(notification));
    }

    private void notifyMentions(Board board, User author, String content) {
        Matcher matcher = MENTION_PATTERN.matcher(content);
        if (!matcher.find()) {
            return;
        }
        matcher.reset();

        List<BoardMember> members = boardMemberRepository.findAllByBoardId(board.getId());
        while (matcher.find()) {
            String handle = matcher.group(1).toLowerCase(Locale.ROOT);
            for (BoardMember member : members) {
                User candidate = member.getUser();
                if (candidate.getId().equals(author.getId())) {
                    continue;
                }
                String emailPrefix = candidate.getEmail().split("@")[0].toLowerCase(Locale.ROOT);
                String nameHandle = candidate.getDisplayName().replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
                if (handle.equals(emailPrefix) || handle.equals(nameHandle)) {
                    notificationRepository.save(new Notification(
                            candidate,
                            board,
                            "MENTION",
                            author.getDisplayName() + " mentioned you on \"" + board.getTitle() + "\""
                    ));
                }
            }
        }
    }

    private Map<String, Long> getReactionCounts(UUID commentId) {
        return reactionRepository.findAllByCommentIdIn(List.of(commentId)).stream()
                .collect(Collectors.groupingBy(CommentReaction::getEmoji, LinkedHashMap::new, Collectors.counting()));
    }

    private CommentResponse toResponse(Comment c, Map<String, Long> reactions) {
        return new CommentResponse(
                c.getId(),
                c.getBoard().getId(),
                c.getElementId(),
                c.getParentId(),
                c.getAuthor().getId(),
                c.getAuthor().getDisplayName(),
                c.getContent(),
                c.isResolved(),
                reactions,
                c.getCreatedAt()
        );
    }

    private String truncate(String value, int maxLen) {
        return value.length() <= maxLen ? value : value.substring(0, maxLen) + "...";
    }
}
