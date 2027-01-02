package com.collabspace.collaboration.repository;

import com.collabspace.collaboration.model.Comment;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentRepository extends JpaRepository<Comment, UUID> {

    @EntityGraph(attributePaths = {"author"})
    List<Comment> findAllByBoardIdOrderByCreatedAtAsc(UUID boardId);

    Optional<Comment> findByIdAndBoardId(UUID id, UUID boardId);
}
