package com.collabspace.versioning.controller;

import com.collabspace.auth.security.UserPrincipal;
import com.collabspace.canvas.dto.CanvasElementDto;
import com.collabspace.versioning.dto.CreateSnapshotRequest;
import com.collabspace.versioning.dto.SnapshotSummaryResponse;
import com.collabspace.versioning.service.VersioningService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/boards/{boardId}/snapshots")
public class VersioningController {

    private final VersioningService versioningService;

    public VersioningController(VersioningService versioningService) {
        this.versioningService = versioningService;
    }

    @GetMapping
    public ResponseEntity<List<SnapshotSummaryResponse>> listSnapshots(
            @PathVariable UUID boardId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(versioningService.listSnapshots(boardId, principal.getId()));
    }

    @PostMapping
    public ResponseEntity<SnapshotSummaryResponse> createSnapshot(
            @PathVariable UUID boardId,
            @Valid @RequestBody CreateSnapshotRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(versioningService.createSnapshot(boardId, request, principal.getId()));
    }

    @PostMapping("/{snapshotId}/restore")
    public ResponseEntity<List<CanvasElementDto>> restoreSnapshot(
            @PathVariable UUID boardId,
            @PathVariable UUID snapshotId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(versioningService.restoreSnapshot(boardId, snapshotId, principal.getId()));
    }
}
