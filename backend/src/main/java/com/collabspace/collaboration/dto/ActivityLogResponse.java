package com.collabspace.collaboration.dto;

import com.collabspace.collaboration.model.ActivityLog;
import java.time.Instant;
import java.util.UUID;

public record ActivityLogResponse(
        UUID id,
        UUID boardId,
        UUID actorId,
        String actorName,
        String actionType,
        String summary,
        Instant createdAt
) {
    public static ActivityLogResponse from(ActivityLog log) {
        return new ActivityLogResponse(
                log.getId(),
                log.getBoard().getId(),
                log.getActor().getId(),
                log.getActor().getDisplayName(),
                log.getActionType(),
                log.getSummary(),
                log.getCreatedAt()
        );
    }
}
