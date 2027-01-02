package com.collabspace.versioning.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateSnapshotRequest(
        @NotBlank(message = "Snapshot label is required")
        @Size(max = 150, message = "Snapshot label cannot exceed 150 characters")
        String label
) {
}
