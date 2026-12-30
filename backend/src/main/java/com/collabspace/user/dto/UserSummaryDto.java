package com.collabspace.user.dto;

import com.collabspace.user.model.User;
import java.util.UUID;

public record UserSummaryDto(
        UUID id,
        String email,
        String displayName,
        String avatarUrl
) {
    public static UserSummaryDto from(User user) {
        return new UserSummaryDto(
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                user.getAvatarUrl()
        );
    }
}
