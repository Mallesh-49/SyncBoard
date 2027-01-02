package com.collabspace.versioning.dto;

import com.collabspace.versioning.model.BoardSnapshot;
import java.time.Instant;
import java.util.UUID;

public record SnapshotSummaryResponse(
        UUID id,
        UUID boardId,
        long version,
        String label,
        int elementCount,
        String createdByName,
        Instant createdAt
) {
    public static SnapshotSummaryResponse from(BoardSnapshot snapshot) {
        return new SnapshotSummaryResponse(
                snapshot.getId(),
                snapshot.getBoard().getId(),
                snapshot.getVersion(),
                snapshot.getLabel(),
                snapshot.getElementsJson() != null ? snapshot.getElementsJson().size() : 0,
                snapshot.getCreatedBy().getDisplayName(),
                snapshot.getCreatedAt()
        );
    }
}
