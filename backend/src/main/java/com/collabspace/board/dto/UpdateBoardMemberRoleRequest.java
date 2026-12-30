package com.collabspace.board.dto;

import com.collabspace.board.model.BoardRole;
import jakarta.validation.constraints.NotNull;

public record UpdateBoardMemberRoleRequest(
        @NotNull(message = "Role is required")
        BoardRole role
) {
}
