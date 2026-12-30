package com.collabspace.board.repository;

import com.collabspace.board.model.BoardMember;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BoardMemberRepository extends JpaRepository<BoardMember, UUID> {

    @EntityGraph(attributePaths = {"board"})
    List<BoardMember> findAllByUserIdAndBoardWorkspaceId(UUID userId, UUID workspaceId);

    @EntityGraph(attributePaths = {"user"})
    List<BoardMember> findAllByBoardId(UUID boardId);

    Optional<BoardMember> findByBoardIdAndUserId(UUID boardId, UUID userId);

    boolean existsByBoardIdAndUserId(UUID boardId, UUID userId);
}
