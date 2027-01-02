package com.collabspace.board.security;

import com.collabspace.board.model.BoardMember;
import com.collabspace.board.model.BoardRole;
import com.collabspace.board.repository.BoardMemberRepository;
import com.collabspace.board.repository.BoardRepository;
import com.collabspace.common.exception.ForbiddenException;
import com.collabspace.common.exception.ResourceNotFoundException;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Centralized board-level RBAC check reused across REST controllers and future WebSocket handlers.
 */
@Service
public class BoardPermissionService {

    private final BoardRepository boardRepository;
    private final BoardMemberRepository boardMemberRepository;

    public BoardPermissionService(
            BoardRepository boardRepository,
            BoardMemberRepository boardMemberRepository
    ) {
        this.boardRepository = boardRepository;
        this.boardMemberRepository = boardMemberRepository;
    }

    @Transactional(readOnly = true)
    public BoardMember requireMember(UUID boardId, UUID userId) {
        if (!boardRepository.existsById(boardId)) {
            throw new ResourceNotFoundException("Board not found");
        }
        return boardMemberRepository.findByBoardIdAndUserId(boardId, userId)
                .orElseThrow(() -> new ForbiddenException("You do not have access to this board"));
    }

    @Transactional(readOnly = true)
    public BoardMember requireEditor(UUID boardId, UUID userId) {
        BoardMember member = requireMember(boardId, userId);
        if (!member.getRole().canEdit()) {
            throw new ForbiddenException("Editor or owner permission required");
        }
        return member;
    }

    @Transactional(readOnly = true)
    public BoardMember requireCommenter(UUID boardId, UUID userId) {
        BoardMember member = requireMember(boardId, userId);
        if (!member.getRole().canComment()) {
            throw new ForbiddenException("Commenter, editor, or owner permission required");
        }
        return member;
    }

    @Transactional(readOnly = true)
    public BoardMember requireOwner(UUID boardId, UUID userId) {
        BoardMember member = requireMember(boardId, userId);
        if (member.getRole() != BoardRole.OWNER) {
            throw new ForbiddenException("Board owner permission required");
        }
        return member;
    }
}
