package com.collabspace.versioning.repository;

import com.collabspace.versioning.model.BoardSnapshot;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BoardSnapshotRepository extends JpaRepository<BoardSnapshot, UUID> {

    @EntityGraph(attributePaths = {"createdBy"})
    List<BoardSnapshot> findTop30ByBoardIdOrderByCreatedAtDesc(UUID boardId);

    Optional<BoardSnapshot> findByIdAndBoardId(UUID id, UUID boardId);
}
