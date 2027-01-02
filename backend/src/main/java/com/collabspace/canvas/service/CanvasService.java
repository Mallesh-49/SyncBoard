package com.collabspace.canvas.service;

import com.collabspace.board.model.BoardMember;
import com.collabspace.board.security.BoardPermissionService;
import com.collabspace.canvas.dto.CanvasElementDto;
import com.collabspace.canvas.dto.SaveCanvasElementRequest;
import com.collabspace.canvas.model.BoardCrdtState;
import com.collabspace.canvas.model.BoardElement;
import com.collabspace.canvas.repository.BoardCrdtStateRepository;
import com.collabspace.canvas.repository.BoardElementRepository;
import com.collabspace.common.exception.ResourceNotFoundException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CanvasService {

    private final BoardElementRepository elementRepository;
    private final BoardCrdtStateRepository crdtStateRepository;
    private final BoardPermissionService permissionService;

    public CanvasService(
            BoardElementRepository elementRepository,
            BoardCrdtStateRepository crdtStateRepository,
            BoardPermissionService permissionService
    ) {
        this.elementRepository = elementRepository;
        this.crdtStateRepository = crdtStateRepository;
        this.permissionService = permissionService;
    }

    @Transactional(readOnly = true)
    public List<CanvasElementDto> listElements(UUID boardId, UUID userId) {
        permissionService.requireMember(boardId, userId);
        return elementRepository.findAllByBoardIdOrderByZIndexAscCreatedAtAsc(boardId).stream()
                .map(CanvasElementDto::from)
                .toList();
    }

    @Transactional
    public CanvasElementDto createElement(UUID boardId, SaveCanvasElementRequest request, UUID userId) {
        BoardMember editor = permissionService.requireEditor(boardId, userId);
        UUID elementId = request.id() != null ? request.id() : UUID.randomUUID();

        BoardElement element = new BoardElement(elementId, editor.getBoard(), request.type());
        applyProperties(element, request, editor);

        return CanvasElementDto.from(elementRepository.save(element));
    }

    @Transactional
    public CanvasElementDto updateElement(
            UUID boardId,
            UUID elementId,
            SaveCanvasElementRequest request,
            UUID userId
    ) {
        BoardMember editor = permissionService.requireEditor(boardId, userId);
        BoardElement element = elementRepository.findByIdAndBoardId(elementId, boardId)
                .orElseThrow(() -> new ResourceNotFoundException("Canvas element not found"));

        element.setType(request.type());
        applyProperties(element, request, editor);
        element.incrementVersion();

        return CanvasElementDto.from(elementRepository.save(element));
    }

    @Transactional
    public void deleteElement(UUID boardId, UUID elementId, UUID userId) {
        permissionService.requireEditor(boardId, userId);
        BoardElement element = elementRepository.findByIdAndBoardId(elementId, boardId)
                .orElseThrow(() -> new ResourceNotFoundException("Canvas element not found"));
        elementRepository.delete(element);
    }

    @Transactional(readOnly = true)
    public Optional<byte[]> getCrdtState(UUID boardId, UUID userId) {
        permissionService.requireMember(boardId, userId);
        return crdtStateRepository.findById(boardId).map(BoardCrdtState::getYjsState);
    }

    @Transactional
    public void saveCrdtState(UUID boardId, byte[] state, UUID userId) {
        BoardMember editor = permissionService.requireEditor(boardId, userId);
        BoardCrdtState entity = crdtStateRepository.findById(boardId)
                .orElseGet(() -> new BoardCrdtState(editor.getBoard(), state, editor.getUser()));
        entity.setYjsState(state);
        entity.setUpdatedBy(editor.getUser());
        crdtStateRepository.save(entity);
    }

    private void applyProperties(BoardElement element, SaveCanvasElementRequest request, BoardMember editor) {
        element.setX(request.x());
        element.setY(request.y());
        element.setWidth(request.width());
        element.setHeight(request.height());
        element.setRotation(request.rotation());
        element.setZIndex(request.zIndex());
        element.setStyleJson(request.style());
        element.setDataJson(request.data());
        element.setUpdatedBy(editor.getUser());
    }
}
