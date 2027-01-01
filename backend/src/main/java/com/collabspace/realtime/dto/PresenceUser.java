package com.collabspace.realtime.dto;

import java.util.UUID;

public record PresenceUser(
        UUID userId,
        String displayName,
        String role
) {
}
