package com.collabspace.versioning.service;

import com.collabspace.board.model.Board;
import com.collabspace.board.model.BoardMember;
import com.collabspace.board.repository.BoardRepository;
import com.collabspace.board.security.BoardPermissionService;
import com.collabspace.canvas.dto.CanvasElementDto;
import com.collabspace.canvas.model.BoardCrdtState;
import com.collabspace.canvas.model.BoardElement;
import com.collabspace.canvas.model.ElementType;
import com.collabspace.canvas.repository.BoardCrdtStateRepository;
import com.collabspace.canvas.repository.BoardElementRepository;
import com.collabspace.collaboration.model.ActivityLog;
import com.collabspace.collaboration.repository.ActivityLogRepository;
import com.collabspace.common.exception.ResourceNotFoundException;
import com.collabspace.versioning.dto.CreateSnapshotRequest;
import com.collabspace.versioning.dto.SnapshotSummaryResponse;
import com.collabspace.versioning.model.BoardSnapshot;
import com.collabspace.versioning.repository.BoardSnapshotRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VersioningService {

    private final BoardSnapshotRepository snapshotRepository;
    private final BoardElementRepository elementRepository;
    private final BoardCrdtStateRepository crdtStateRepository;
    private final BoardRepository boardRepository;
    private final ActivityLogRepository activityLogRepository;
    private final BoardPermissionService permissionService;
    private final ObjectMapper objectMapper;

    public VersioningService(
            BoardSnapshotRepository snapshotRepository,
            BoardElementRepository elementRepository,
            BoardCrdtStateRepository crdtStateRepository,
            BoardRepository boardRepository,
            ActivityLogRepository activityLogRepository,
            BoardPermissionService permissionService,
            ObjectMapper objectMapper
    ) {
        this.snapshotRepository = snapshotRepository;
        this.elementRepository = elementRepository;
        this.crdtStateRepository = crdtStateRepository;
        this.boardRepository = boardRepository;
        this.activityLogRepository = activityLogRepository;
        this.permissionService = permissionService;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<SnapshotSummaryResponse> listSnapshots(UUID boardId, UUID userId) {
        permissionService.requireMember(boardId, userId);
        return snapshotRepository.findTop30ByBoardIdOrderByCreatedAtDesc(boardId).stream()
                .map(SnapshotSummaryResponse::from)
                .toList();
    }

    @Transactional
    public SnapshotSummaryResponse createSnapshot(UUID boardId, CreateSnapshotRequest request, UUID userId) {
        BoardMember editor = permissionService.requireEditor(boardId, userId);
        Board board = editor.getBoard();

        List<CanvasElementDto> elements = elementRepository
                .findAllByBoardIdOrderByZIndexAscCreatedAtAsc(boardId)
                .stream()
                .map(CanvasElementDto::from)
                .toList();

        List<Map<String, Object>> serializedElements = objectMapper.convertValue(
                elements,
                new TypeReference<>() {}
        );

        byte[] yjsState = crdtStateRepository.findById(boardId)
                .map(BoardCrdtState::getYjsState)
                .orElse(null);

        long nextVersion = board.incrementVersion();
        boardRepository.save(board);

        BoardSnapshot snapshot = snapshotRepository.save(new BoardSnapshot(
                board,
                nextVersion,
                request.label().trim(),
                serializedElements,
                yjsState,
                editor.getUser()
        ));

        activityLogRepository.save(new ActivityLog(
                board,
                editor.getUser(),
                "SNAPSHOT_CREATED",
                editor.getUser().getDisplayName() + " saved snapshot \"" + snapshot.getLabel() + "\" (v" + nextVersion + ")",
                Map.of("snapshotId", snapshot.getId().toString(), "version", nextVersion)
        ));

        return SnapshotSummaryResponse.from(snapshot);
    }

    @Transactional
    public List<CanvasElementDto> restoreSnapshot(UUID boardId, UUID snapshotId, UUID userId) {
        BoardMember editor = permissionService.requireEditor(boardId, userId);
        Board board = editor.getBoard();

        BoardSnapshot snapshot = snapshotRepository.findByIdAndBoardId(snapshotId, boardId)
                .orElseThrow(() -> new ResourceNotFoundException("Snapshot not found"));

        elementRepository.deleteAllByBoardId(boardId);
        elementRepository.flush();

        List<BoardElement> restored = snapshot.getElementsJson().stream()
                .map(raw -> toEntity(raw, board, editor))
                .toList();
        List<BoardElement> saved = elementRepository.saveAll(restored);

        if (snapshot.getYjsState() != null) {
            BoardCrdtState crdt = crdtStateRepository.findById(boardId)
                    .orElseGet(() -> new BoardCrdtState(board, snapshot.getYjsState(), editor.getUser()));
            crdt.setYjsState(snapshot.getYjsState());
            crdt.setUpdatedBy(editor.getUser());
            crdtStateRepository.save(crdt);
        } else {
            crdtStateRepository.deleteById(boardId);
        }

        activityLogRepository.save(new ActivityLog(
                board,
                editor.getUser(),
                "SNAPSHOT_RESTORED",
                editor.getUser().getDisplayName() + " restored snapshot \"" + snapshot.getLabel() + "\" (v" + snapshot.getVersion() + ")",
                Map.of("snapshotId", snapshot.getId().toString(), "version", snapshot.getVersion())
        ));

        return saved.stream().map(CanvasElementDto::from).toList();
    }

    @SuppressWarnings("unchecked")
    private BoardElement toEntity(Map<String, Object> raw, Board board, BoardMember editor) {
        UUID id = raw.get("id") != null ? UUID.fromString(String.valueOf(raw.get("id"))) : UUID.randomUUID();
        ElementType type = ElementType.valueOf(String.valueOf(raw.get("type")));

        BoardElement el = new BoardElement(id, board, type);
        el.setX(toDouble(raw.get("x")));
        el.setY(toDouble(raw.get("y")));
        el.setWidth(toDouble(raw.get("width")));
        el.setHeight(toDouble(raw.get("height")));
        el.setRotation(toDouble(raw.get("rotation")));
        el.setZIndex(raw.get("zIndex") != null ? ((Number) raw.get("zIndex")).intValue() : 0);
        el.setStyleJson((Map<String, Object>) raw.get("style"));
        el.setDataJson((Map<String, Object>) raw.get("data"));
        el.setUpdatedBy(editor.getUser());
        return el;
    }

    private double toDouble(Object value) {
        return value instanceof Number n ? n.doubleValue() : 0.0;
    }
}
