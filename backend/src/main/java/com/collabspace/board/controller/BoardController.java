package com.collabspace.board.controller;

import com.collabspace.auth.security.UserPrincipal;
import com.collabspace.board.dto.BoardMemberResponse;
import com.collabspace.board.dto.BoardResponse;
import com.collabspace.board.dto.CreateBoardRequest;
import com.collabspace.board.dto.UpdateBoardMemberRoleRequest;
import com.collabspace.board.dto.UpdateBoardRequest;
import com.collabspace.board.service.BoardService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class BoardController {

    private final BoardService boardService;

    public BoardController(BoardService boardService) {
        this.boardService = boardService;
    }

    @PostMapping("/workspaces/{workspaceId}/boards")
    public ResponseEntity<BoardResponse> createBoard(
            @PathVariable UUID workspaceId,
            @Valid @RequestBody CreateBoardRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(boardService.createBoard(workspaceId, request, principal.getId()));
    }

    @GetMapping("/workspaces/{workspaceId}/boards")
    public ResponseEntity<List<BoardResponse>> listWorkspaceBoards(
            @PathVariable UUID workspaceId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(boardService.listWorkspaceBoards(workspaceId, principal.getId()));
    }

    @GetMapping("/boards/{boardId}")
    public ResponseEntity<BoardResponse> getBoard(
            @PathVariable UUID boardId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(boardService.getBoard(boardId, principal.getId()));
    }

    @PatchMapping("/boards/{boardId}")
    public ResponseEntity<BoardResponse> updateBoard(
            @PathVariable UUID boardId,
            @Valid @RequestBody UpdateBoardRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(boardService.updateBoard(boardId, request, principal.getId()));
    }

    @DeleteMapping("/boards/{boardId}")
    public ResponseEntity<Void> deleteBoard(
            @PathVariable UUID boardId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        boardService.deleteBoard(boardId, principal.getId());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/boards/{boardId}/members")
    public ResponseEntity<List<BoardMemberResponse>> listMembers(
            @PathVariable UUID boardId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(boardService.listMembers(boardId, principal.getId()));
    }

    @PatchMapping("/boards/{boardId}/members/{userId}")
    public ResponseEntity<BoardMemberResponse> updateMemberRole(
            @PathVariable UUID boardId,
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateBoardMemberRoleRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(boardService.updateMemberRole(boardId, userId, request, principal.getId()));
    }

    @DeleteMapping("/boards/{boardId}/members/{userId}")
    public ResponseEntity<Void> removeMember(
            @PathVariable UUID boardId,
            @PathVariable UUID userId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        boardService.removeMember(boardId, userId, principal.getId());
        return ResponseEntity.noContent().build();
    }
}
