package com.collabspace.realtime.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.UUID;

public record WsMessage(
        WsMessageType type,
        UUID senderId,
        String senderName,
        JsonNode payload
) {
}
