package com.collabspace.board.dto;

import jakarta.validation.constraints.Size;

public record UpdateBoardRequest(
        @Size(min = 1, max = 150, message = "Board title must be between 1 and 150 characters")
        String title,

        @Size(max = 2000, message = "Description cannot exceed 2000 characters")
        String description,

        Boolean archived
) {
}
