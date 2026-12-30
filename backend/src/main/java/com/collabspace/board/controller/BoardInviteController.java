package com.collabspace.board.controller;

import com.collabspace.auth.security.UserPrincipal;
import com.collabspace.board.dto.BoardInviteResponse;
import com.collabspace.board.dto.BoardResponse;
import com.collabspace.board.dto.CreateBoardInviteRequest;
import com.collabspace.board.service.BoardInviteService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class BoardInviteController {

    private final BoardInviteService inviteService;

    public BoardInviteController(BoardInviteService inviteService) {
        this.inviteService = inviteService;
    }

    @PostMapping("/boards/{boardId}/invites")
    public ResponseEntity<BoardInviteResponse> createInvite(
            @PathVariable UUID boardId,
            @Valid @RequestBody CreateBoardInviteRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(inviteService.createInvite(boardId, request, principal.getId()));
    }

    @GetMapping("/boards/{boardId}/invites")
    public ResponseEntity<List<BoardInviteResponse>> listPendingInvites(
            @PathVariable UUID boardId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(inviteService.listPendingInvites(boardId, principal.getId()));
    }

    @PostMapping("/invites/{token}/accept")
    public ResponseEntity<BoardResponse> acceptInvite(
            @PathVariable String token,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(inviteService.acceptInvite(token, principal.getId()));
    }
}
