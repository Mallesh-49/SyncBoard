package com.collabspace.collaboration.dto;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record CommentResponse(
        UUID id,
        UUID boardId,
        UUID elementId,
        UUID parentId,
        UUID authorId,
        String authorName,
        String content,
        boolean resolved,
        Map<String, Long> reactions,
        Instant createdAt
) {
}
