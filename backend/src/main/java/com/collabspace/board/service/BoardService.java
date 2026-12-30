package com.collabspace.board.service;

import com.collabspace.board.dto.BoardMemberResponse;
import com.collabspace.board.dto.BoardResponse;
import com.collabspace.board.dto.CreateBoardRequest;
import com.collabspace.board.dto.UpdateBoardMemberRoleRequest;
import com.collabspace.board.dto.UpdateBoardRequest;
import com.collabspace.board.model.Board;
import com.collabspace.board.model.BoardMember;
import com.collabspace.board.model.BoardRole;
import com.collabspace.board.repository.BoardMemberRepository;
import com.collabspace.board.repository.BoardRepository;
import com.collabspace.board.security.BoardPermissionService;
import com.collabspace.common.exception.ResourceNotFoundException;
import com.collabspace.user.model.User;
import com.collabspace.user.repository.UserRepository;
import com.collabspace.workspace.model.WorkspaceMember;
import com.collabspace.workspace.service.WorkspaceService;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BoardService {

    private final BoardRepository boardRepository;
    private final BoardMemberRepository boardMemberRepository;
    private final WorkspaceService workspaceService;
    private final BoardPermissionService permissionService;
    private final UserRepository userRepository;

    public BoardService(
            BoardRepository boardRepository,
            BoardMemberRepository boardMemberRepository,
            WorkspaceService workspaceService,
            BoardPermissionService permissionService,
            UserRepository userRepository
    ) {
        this.boardRepository = boardRepository;
        this.boardMemberRepository = boardMemberRepository;
        this.workspaceService = workspaceService;
        this.permissionService = permissionService;
        this.userRepository = userRepository;
    }

    @Transactional
    public BoardResponse createBoard(UUID workspaceId, CreateBoardRequest request, UUID userId) {
        WorkspaceMember workspaceMember = workspaceService.requireMembership(workspaceId, userId);
        User creator = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Board board = boardRepository.save(new Board(
                workspaceMember.getWorkspace(),
                request.title().trim(),
                request.description() != null ? request.description().trim() : null,
                creator
        ));
        boardMemberRepository.save(new BoardMember(board, creator, BoardRole.OWNER));

        return BoardResponse.from(board, BoardRole.OWNER);
    }

    @Transactional(readOnly = true)
    public List<BoardResponse> listWorkspaceBoards(UUID workspaceId, UUID userId) {
        workspaceService.requireMembership(workspaceId, userId);
        return boardMemberRepository.findAllByUserIdAndBoardWorkspaceId(userId, workspaceId).stream()
                .filter(member -> !member.getBoard().isArchived())
                .map(member -> BoardResponse.from(member.getBoard(), member.getRole()))
                .toList();
    }

    @Transactional(readOnly = true)
    public BoardResponse getBoard(UUID boardId, UUID userId) {
        BoardMember member = permissionService.requireMember(boardId, userId);
        return BoardResponse.from(member.getBoard(), member.getRole());
    }

    @Transactional
    public BoardResponse updateBoard(UUID boardId, UpdateBoardRequest request, UUID userId) {
        BoardMember member = permissionService.requireEditor(boardId, userId);
        Board board = member.getBoard();

        if (request.title() != null && !request.title().isBlank()) {
            board.setTitle(request.title().trim());
        }
        if (request.description() != null) {
            board.setDescription(request.description().trim());
        }
        if (request.archived() != null) {
            permissionService.requireOwner(boardId, userId);
            board.setArchived(request.archived());
        }

        Board saved = boardRepository.save(board);
        return BoardResponse.from(saved, member.getRole());
    }

    @Transactional
    public void deleteBoard(UUID boardId, UUID userId) {
        BoardMember owner = permissionService.requireOwner(boardId, userId);
        boardRepository.delete(owner.getBoard());
    }

    @Transactional(readOnly = true)
    public List<BoardMemberResponse> listMembers(UUID boardId, UUID userId) {
        permissionService.requireMember(boardId, userId);
        return boardMemberRepository.findAllByBoardId(boardId).stream()
                .map(BoardMemberResponse::from)
                .toList();
    }

    @Transactional
    public BoardMemberResponse updateMemberRole(
            UUID boardId,
            UUID targetUserId,
            UpdateBoardMemberRoleRequest request,
            UUID actorId
    ) {
        permissionService.requireOwner(boardId, actorId);
        if (targetUserId.equals(actorId) && request.role() != BoardRole.OWNER) {
            throw new IllegalArgumentException("Board owner cannot downgrade their own role");
        }

        BoardMember target = boardMemberRepository.findByBoardIdAndUserId(boardId, targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Board member not found"));

        target.setRole(request.role());
        return BoardMemberResponse.from(boardMemberRepository.save(target));
    }

    @Transactional
    public void removeMember(UUID boardId, UUID targetUserId, UUID actorId) {
        permissionService.requireOwner(boardId, actorId);
        if (targetUserId.equals(actorId)) {
            throw new IllegalArgumentException("Board owner cannot remove themselves");
        }

        BoardMember target = boardMemberRepository.findByBoardIdAndUserId(boardId, targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Board member not found"));
        boardMemberRepository.delete(target);
    }
}
