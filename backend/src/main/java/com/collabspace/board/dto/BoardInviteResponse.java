package com.collabspace.board.dto;

import com.collabspace.board.model.BoardInvite;
import com.collabspace.board.model.BoardRole;
import java.time.Instant;
import java.util.UUID;

public record BoardInviteResponse(
        UUID id,
        UUID boardId,
        String email,
        String token,
        BoardRole role,
        Instant expiresAt,
        Instant acceptedAt
) {
    public static BoardInviteResponse from(BoardInvite invite) {
        return new BoardInviteResponse(
                invite.getId(),
                invite.getBoard().getId(),
                invite.getEmail(),
                invite.getToken(),
                invite.getRole(),
                invite.getExpiresAt(),
                invite.getAcceptedAt()
        );
    }
}
