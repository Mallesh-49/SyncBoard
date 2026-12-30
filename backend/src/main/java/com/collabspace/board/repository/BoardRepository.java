package com.collabspace.board.repository;

import com.collabspace.board.model.Board;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BoardRepository extends JpaRepository<Board, UUID> {

    List<Board> findAllByWorkspaceIdAndArchivedFalseOrderByUpdatedAtDesc(UUID workspaceId);
}
