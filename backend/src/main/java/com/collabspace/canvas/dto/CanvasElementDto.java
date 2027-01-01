package com.collabspace.canvas.dto;

import com.collabspace.canvas.model.BoardElement;
import com.collabspace.canvas.model.ElementType;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record CanvasElementDto(
        UUID id,
        UUID boardId,
        ElementType type,
        double x,
        double y,
        double width,
        double height,
        double rotation,
        int zIndex,
        Map<String, Object> style,
        Map<String, Object> data,
        long version,
        Instant updatedAt
) {
    public static CanvasElementDto from(BoardElement element) {
        return new CanvasElementDto(
                element.getId(),
                element.getBoard().getId(),
                element.getType(),
                element.getX(),
                element.getY(),
                element.getWidth(),
                element.getHeight(),
                element.getRotation(),
                element.getZIndex(),
                element.getStyleJson(),
                element.getDataJson(),
                element.getVersion(),
                element.getUpdatedAt()
        );
    }
}
