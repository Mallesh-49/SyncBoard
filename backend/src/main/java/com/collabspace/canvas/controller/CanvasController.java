package com.collabspace.canvas.controller;

import com.collabspace.auth.security.UserPrincipal;
import com.collabspace.canvas.dto.CanvasElementDto;
import com.collabspace.canvas.dto.SaveCanvasElementRequest;
import com.collabspace.canvas.service.CanvasService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/boards/{boardId}/elements")
public class CanvasController {

    private final CanvasService canvasService;

    public CanvasController(CanvasService canvasService) {
        this.canvasService = canvasService;
    }

    @GetMapping
    public ResponseEntity<List<CanvasElementDto>> listElements(
            @PathVariable UUID boardId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(canvasService.listElements(boardId, principal.getId()));
    }

    @PostMapping
    public ResponseEntity<CanvasElementDto> createElement(
            @PathVariable UUID boardId,
            @Valid @RequestBody SaveCanvasElementRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(canvasService.createElement(boardId, request, principal.getId()));
    }

    @PutMapping("/{elementId}")
    public ResponseEntity<CanvasElementDto> updateElement(
            @PathVariable UUID boardId,
            @PathVariable UUID elementId,
            @Valid @RequestBody SaveCanvasElementRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(canvasService.updateElement(boardId, elementId, request, principal.getId()));
    }

    @DeleteMapping("/{elementId}")
    public ResponseEntity<Void> deleteElement(
            @PathVariable UUID boardId,
            @PathVariable UUID elementId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        canvasService.deleteElement(boardId, elementId, principal.getId());
        return ResponseEntity.noContent().build();
    }
}
