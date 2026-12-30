package com.collabspace.board.dto;

import com.collabspace.board.model.BoardMember;
import com.collabspace.board.model.BoardRole;
import java.time.Instant;
import java.util.UUID;

public record BoardMemberResponse(
        UUID userId,
        String email,
        String displayName,
        BoardRole role,
        Instant joinedAt
) {
    public static BoardMemberResponse from(BoardMember member) {
        return new BoardMemberResponse(
                member.getUser().getId(),
                member.getUser().getEmail(),
                member.getUser().getDisplayName(),
                member.getRole(),
                member.getJoinedAt()
        );
    }
}
