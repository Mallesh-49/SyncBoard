package com.collabspace.board.dto;

import com.collabspace.board.model.Board;
import com.collabspace.board.model.BoardRole;
import java.time.Instant;
import java.util.UUID;

public record BoardResponse(
        UUID id,
        UUID workspaceId,
        String title,
        String description,
        boolean archived,
        long currentVersion,
        BoardRole role,
        Instant createdAt,
        Instant updatedAt
) {
    public static BoardResponse from(Board board, BoardRole role) {
        return new BoardResponse(
                board.getId(),
                board.getWorkspace().getId(),
                board.getTitle(),
                board.getDescription(),
                board.isArchived(),
                board.getCurrentVersion(),
                role,
                board.getCreatedAt(),
                board.getUpdatedAt()
        );
    }
}
