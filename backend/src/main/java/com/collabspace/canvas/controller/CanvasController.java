package com.collabspace.canvas.controller;

import com.collabspace.auth.security.UserPrincipal;
import com.collabspace.canvas.dto.CanvasElementDto;
import com.collabspace.canvas.dto.SaveCanvasElementRequest;
import com.collabspace.canvas.service.CanvasService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
@RequestMapping("/api/v1/boards/{boardId}")
public class CanvasController {

    private final CanvasService canvasService;

    public CanvasController(CanvasService canvasService) {
        this.canvasService = canvasService;
    }

    @GetMapping("/elements")
    public ResponseEntity<List<CanvasElementDto>> listElements(
            @PathVariable UUID boardId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(canvasService.listElements(boardId, principal.getId()));
    }

    @PostMapping("/elements")
    public ResponseEntity<CanvasElementDto> createElement(
            @PathVariable UUID boardId,
            @Valid @RequestBody SaveCanvasElementRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(canvasService.createElement(boardId, request, principal.getId()));
    }

    @PutMapping("/elements/{elementId}")
    public ResponseEntity<CanvasElementDto> updateElement(
            @PathVariable UUID boardId,
            @PathVariable UUID elementId,
            @Valid @RequestBody SaveCanvasElementRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(canvasService.updateElement(boardId, elementId, request, principal.getId()));
    }

    @DeleteMapping("/elements/{elementId}")
    public ResponseEntity<Void> deleteElement(
            @PathVariable UUID boardId,
            @PathVariable UUID elementId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        canvasService.deleteElement(boardId, elementId, principal.getId());
        return ResponseEntity.noContent().build();
    }

    @GetMapping(value = "/crdt-state", produces = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public ResponseEntity<byte[]> getCrdtState(
            @PathVariable UUID boardId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return canvasService.getCrdtState(boardId, principal.getId())
                .map(bytes -> ResponseEntity.ok()
                        .contentType(MediaType.APPLICATION_OCTET_STREAM)
                        .body(bytes))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping(value = "/crdt-state", consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public ResponseEntity<Void> saveCrdtState(
            @PathVariable UUID boardId,
            @RequestBody byte[] state,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        canvasService.saveCrdtState(boardId, state, principal.getId());
        return ResponseEntity.noContent().build();
    }
}
