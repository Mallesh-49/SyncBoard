package com.collabspace.workspace.dto;

import com.collabspace.workspace.model.Workspace;
import com.collabspace.workspace.model.WorkspaceRole;
import java.time.Instant;
import java.util.UUID;

public record WorkspaceResponse(
        UUID id,
        String name,
        String slug,
        WorkspaceRole role,
        Instant createdAt
) {
    public static WorkspaceResponse from(Workspace workspace, WorkspaceRole role) {
        return new WorkspaceResponse(
                workspace.getId(),
                workspace.getName(),
                workspace.getSlug(),
                role,
                workspace.getCreatedAt()
        );
    }
}
