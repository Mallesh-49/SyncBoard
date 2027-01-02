package com.collabspace.canvas.repository;

import com.collabspace.canvas.model.BoardElement;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BoardElementRepository extends JpaRepository<BoardElement, UUID> {

    @Query("""
        SELECT be
        FROM BoardElement be
        WHERE be.board.id = :boardId
        ORDER BY be.zIndex ASC, be.createdAt ASC
        """)
    List<BoardElement> findAllByBoardIdOrderByZIndexAscCreatedAtAsc(
            @Param("boardId") UUID boardId
    );

    Optional<BoardElement> findByIdAndBoardId(UUID id, UUID boardId);

    void deleteAllByBoardId(UUID boardId);
}
