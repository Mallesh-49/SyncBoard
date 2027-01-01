package com.collabspace.canvas.repository;

import com.collabspace.canvas.model.BoardElement;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BoardElementRepository extends JpaRepository<BoardElement, UUID> {

    List<BoardElement> findAllByBoardIdOrderByZIndexAscCreatedAtAsc(UUID boardId);

    Optional<BoardElement> findByIdAndBoardId(UUID id, UUID boardId);
}
