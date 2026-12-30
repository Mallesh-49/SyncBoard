package com.collabspace.board.service;

import com.collabspace.board.dto.BoardInviteResponse;
import com.collabspace.board.dto.BoardResponse;
import com.collabspace.board.dto.CreateBoardInviteRequest;
import com.collabspace.board.model.BoardInvite;
import com.collabspace.board.model.BoardMember;
import com.collabspace.board.model.BoardRole;
import com.collabspace.board.repository.BoardInviteRepository;
import com.collabspace.board.repository.BoardMemberRepository;
import com.collabspace.board.security.BoardPermissionService;
import com.collabspace.common.exception.ConflictException;
import com.collabspace.common.exception.ForbiddenException;
import com.collabspace.common.exception.ResourceNotFoundException;
import com.collabspace.user.model.User;
import com.collabspace.user.repository.UserRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BoardInviteService {

    private final BoardInviteRepository inviteRepository;
    private final BoardMemberRepository boardMemberRepository;
    private final BoardPermissionService permissionService;
    private final UserRepository userRepository;

    public BoardInviteService(
            BoardInviteRepository inviteRepository,
            BoardMemberRepository boardMemberRepository,
            BoardPermissionService permissionService,
            UserRepository userRepository
    ) {
        this.inviteRepository = inviteRepository;
        this.boardMemberRepository = boardMemberRepository;
        this.permissionService = permissionService;
        this.userRepository = userRepository;
    }

    @Transactional
    public BoardInviteResponse createInvite(UUID boardId, CreateBoardInviteRequest request, UUID actorId) {
        BoardMember owner = permissionService.requireOwner(boardId, actorId);
        if (request.role() == BoardRole.OWNER) {
            throw new IllegalArgumentException("Cannot invite a user as OWNER");
        }

        String token = UUID.randomUUID().toString().replace("-", "");
        Instant expiresAt = Instant.now().plus(7, ChronoUnit.DAYS);

        BoardInvite invite = inviteRepository.save(new BoardInvite(
                owner.getBoard(),
                request.email().trim().toLowerCase(),
                token,
                request.role(),
                owner.getUser(),
                expiresAt
        ));
        return BoardInviteResponse.from(invite);
    }

    @Transactional(readOnly = true)
    public List<BoardInviteResponse> listPendingInvites(UUID boardId, UUID actorId) {
        permissionService.requireOwner(boardId, actorId);
        return inviteRepository.findAllByBoardIdAndAcceptedAtIsNull(boardId).stream()
                .map(BoardInviteResponse::from)
                .toList();
    }

    @Transactional
    public BoardResponse acceptInvite(String token, UUID userId) {
        BoardInvite invite = inviteRepository.findByToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("Invite not found"));

        if (invite.getAcceptedAt() != null) {
            throw new ConflictException("Invite has already been accepted");
        }
        if (invite.getExpiresAt().isBefore(Instant.now())) {
            throw new IllegalArgumentException("Invite has expired");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!invite.getEmail().equalsIgnoreCase(user.getEmail())) {
            throw new ForbiddenException("This invite was issued for a different email address");
        }

        if (boardMemberRepository.existsByBoardIdAndUserId(invite.getBoard().getId(), userId)) {
            throw new ConflictException("You are already a member of this board");
        }

        boardMemberRepository.save(new BoardMember(invite.getBoard(), user, invite.getRole()));
        invite.setAcceptedAt(Instant.now());
        inviteRepository.save(invite);

        return BoardResponse.from(invite.getBoard(), invite.getRole());
    }
}
