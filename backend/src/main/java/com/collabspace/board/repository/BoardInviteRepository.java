package com.collabspace.board.repository;

import com.collabspace.board.model.BoardInvite;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BoardInviteRepository extends JpaRepository<BoardInvite, UUID> {

    @EntityGraph(attributePaths = {"board", "invitedBy"})
    Optional<BoardInvite> findByToken(String token);

    List<BoardInvite> findAllByBoardIdAndAcceptedAtIsNull(UUID boardId);
}
