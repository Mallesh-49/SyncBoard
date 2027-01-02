package com.collabspace.collaboration.controller;

import com.collabspace.auth.security.UserPrincipal;
import com.collabspace.collaboration.dto.ActivityLogResponse;
import com.collabspace.collaboration.dto.CommentResponse;
import com.collabspace.collaboration.dto.CreateCommentRequest;
import com.collabspace.collaboration.dto.NotificationResponse;
import com.collabspace.collaboration.dto.ReactionRequest;
import com.collabspace.collaboration.service.CollaborationService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class CollaborationController {

    private final CollaborationService collaborationService;

    public CollaborationController(CollaborationService collaborationService) {
        this.collaborationService = collaborationService;
    }

    @GetMapping("/boards/{boardId}/comments")
    public ResponseEntity<List<CommentResponse>> listComments(
            @PathVariable UUID boardId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(collaborationService.listComments(boardId, principal.getId()));
    }

    @PostMapping("/boards/{boardId}/comments")
    public ResponseEntity<CommentResponse> createComment(
            @PathVariable UUID boardId,
            @Valid @RequestBody CreateCommentRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(collaborationService.createComment(boardId, request, principal.getId()));
    }

    @PatchMapping("/boards/{boardId}/comments/{commentId}/resolve")
    public ResponseEntity<CommentResponse> toggleResolve(
            @PathVariable UUID boardId,
            @PathVariable UUID commentId,
            @RequestBody Map<String, Boolean> body,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        boolean resolved = Boolean.TRUE.equals(body.get("resolved"));
        return ResponseEntity.ok(collaborationService.toggleResolve(boardId, commentId, resolved, principal.getId()));
    }

    @PostMapping("/boards/{boardId}/comments/{commentId}/reactions")
    public ResponseEntity<CommentResponse> toggleReaction(
            @PathVariable UUID boardId,
            @PathVariable UUID commentId,
            @Valid @RequestBody ReactionRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(
                collaborationService.toggleReaction(boardId, commentId, request.emoji(), principal.getId())
        );
    }

    @GetMapping("/boards/{boardId}/activity")
    public ResponseEntity<List<ActivityLogResponse>> listActivity(
            @PathVariable UUID boardId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(collaborationService.listActivity(boardId, principal.getId()));
    }

    @GetMapping("/notifications")
    public ResponseEntity<List<NotificationResponse>> listNotifications(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(collaborationService.listNotifications(principal.getId()));
    }

    @PatchMapping("/notifications/{notificationId}/read")
    public ResponseEntity<NotificationResponse> markRead(
            @PathVariable UUID notificationId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(collaborationService.markNotificationRead(notificationId, principal.getId()));
    }
}
