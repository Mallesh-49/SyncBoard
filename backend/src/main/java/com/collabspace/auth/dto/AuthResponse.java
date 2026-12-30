package com.collabspace.auth.dto;

import com.collabspace.user.dto.UserSummaryDto;

public record AuthResponse(
        String accessToken,
        String tokenType,
        UserSummaryDto user
) {
    public AuthResponse(String accessToken, UserSummaryDto user) {
        this(accessToken, "Bearer", user);
    }
}
