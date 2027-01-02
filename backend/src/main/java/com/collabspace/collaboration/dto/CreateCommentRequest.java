package com.collabspace.collaboration.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CreateCommentRequest(
        UUID elementId,
        UUID parentId,

        @NotBlank(message = "Comment content is required")
        @Size(max = 4000, message = "Comment cannot exceed 4000 characters")
        String content
) {
}
