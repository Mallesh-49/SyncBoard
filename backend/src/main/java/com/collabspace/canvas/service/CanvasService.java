package com.collabspace.canvas.service;

import com.collabspace.board.model.BoardMember;
import com.collabspace.board.security.BoardPermissionService;
import com.collabspace.canvas.dto.CanvasElementDto;
import com.collabspace.canvas.dto.SaveCanvasElementRequest;
import com.collabspace.canvas.model.BoardElement;
import com.collabspace.canvas.repository.BoardElementRepository;
import com.collabspace.common.exception.ResourceNotFoundException;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CanvasService {

    private final BoardElementRepository elementRepository;
    private final BoardPermissionService permissionService;

    public CanvasService(
            BoardElementRepository elementRepository,
            BoardPermissionService permissionService
    ) {
        this.elementRepository = elementRepository;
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
