package com.collabspace.canvas.dto;

import com.collabspace.canvas.model.ElementType;
import jakarta.validation.constraints.NotNull;
import java.util.Map;
import java.util.UUID;

public record SaveCanvasElementRequest(
        UUID id,

        @NotNull(message = "Element type is required")
        ElementType type,

        double x,
        double y,
        double width,
        double height,
        double rotation,
        int zIndex,
        Map<String, Object> style,
        Map<String, Object> data
) {
}
